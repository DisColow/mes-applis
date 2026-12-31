class_name Quetes
extends Node3D
## Les quêtes de la partie. La grande est celle du mode en cours (Monde.grande_quete) ; les petites s'ajoutent
## avec `ajoute`, de n'importe où. Une seule est suivie à la fois : la flèche et le bandeau du haut la montrent.
## L'écran est dans quetes_vue.gd, la description d'une quête dans quete.gd.

signal apparue(q: Quete)
signal acceptee(q: Quete)
signal etape_finie(q: Quete)
signal finie(q: Quete)

const PORTEE := 4.8  ## Pour parler à quelqu'un.
const RYTHME := 0.2

var monde: Monde
var liste: Array[Quete] = []
var suivie: Quete  ## null : la grande quête.
var livrees := {}  ## Livraisons réussies dans cette partie.
var _tour := 0.0
var _signes := {}  ## Quête -> le point d'exclamation au-dessus de sa donneuse.
var _t := 0.0


func _ready() -> void:
	if monde.complete():  # Seulement dans les régions : ailleurs, une seule quête à la fois.
		monde.livraisons.finie.connect(func(b: Dictionary) -> void:
			if b.fin == Livraisons.Fin.LIVREE:
				livrees[b.livraison] = true)
		if monde is Normopole:
			_ville()
		else:
			_catalogue()


# --- Pour les autres fichiers --------------------------------------------------------

func ajoute(q: Quete) -> Quete:
	assert(trouve(q.id) == null, "Deux quêtes ont le même nom de code : " + q.id)
	liste.append(q)
	return q


func trouve(id: String) -> Quete:
	for q in liste:
		if q.id == id:
			return q
	return null


## Les petites quêtes attendent la fin de la mission, et se taisent dans les modes à part.
func ouvertes() -> bool:
	return monde.en_jeu and monde.mission == null and monde.armee == null and not liste.is_empty()


func accepte(q: Quete) -> void:
	if q.etat != Quete.Etat.PROPOSEE:
		return
	q.etat = Quete.Etat.EN_COURS
	q.neuve = false
	suivie = q
	acceptee.emit(q)


func suis(q: Quete) -> void:
	suivie = q if q and q.etat != Quete.Etat.FINIE else null


## La quête suivie, si elle compte en ce moment.
func en_vue() -> Quete:
	return suivie if ouvertes() else null


## Quelqu'un à qui parler, juste à côté.
func proche() -> Quete:
	if not ouvertes() or monde.livraisons.active >= 0 or monde.plaine.defi or monde.heros.envol.vole or monde.heros.planche.active:
		return null
	for q in liste:
		if q.etat == Quete.Etat.PROPOSEE and monde.heros.position.distance_to(sol(q.donneur.ou.call())) < PORTEE:
			return q
	return null


func neuves() -> int:
	return liste.filter(func(q: Quete) -> bool: return q.neuve).size() if ouvertes() else 0


func sol(p: Vector3) -> Vector3:
	return Vector3(p.x, monde.hauteur(p.x, p.z), p.z)


## Pour aller dans la Grande Plaine ou au mont Bobo, il faut d'abord passer par leur col.
func chemin(p: Vector3) -> Vector3:
	var barre := monde.barrages.devant(p)
	if barre >= 0:  # Un barrage de NORMA d'abord.
		return monde.barrages.entree(barre)
	var x := monde.heros.position.x
	if not monde.heros.envol.vole:
		var plaine := p.x > Plaine.X0
		var montagne := p.x < Montagne.X1
		if plaine != (x > Plaine.X0 - (6.0 if plaine else 0.0)):  # À six mètres du col, on montre déjà la suite.
			var col: float = Vallon.COL if (monde.heros.position.z if plaine else p.z) < -190.0 else Plaine.PASSAGE  # Deux cols : le plus près de celui des deux qui est à l'ouest.
			return sol(Vector3(Plaine.X0, 0, col))
		if montagne != (x < Montagne.X1 + (6.0 if montagne else 0.0)):
			return sol(Vector3(Montagne.X1, 0, Montagne.PASSAGE))
	return p


func plus_proche(l: Array) -> Node3D:
	var r: Node3D = null
	var mieux := INF
	for n: Node3D in l:
		var d := n.global_position.distance_squared_to(monde.heros.position)
		if d < mieux:
			mieux = d
			r = n
	return r


# --- Déroulé --------------------------------------------------------------------------

func _process(dt: float) -> void:
	_t += dt
	for q: Quete in _signes:
		var n: Node3D = _signes[q]
		n.visible = q.etat == Quete.Etat.PROPOSEE and ouvertes()
		if n.visible:
			n.position = sol(q.donneur.ou.call()) + Vector3.UP * (3.75 + 0.18 * sin(_t * 4.0))
			n.rotation.y = _t * 1.6
	_tour -= dt
	if _tour > 0.0 or not ouvertes() or monde.heros.fige:
		return
	_tour = RYTHME
	for q in liste.duplicate():
		_suit(q)


func _suit(q: Quete) -> void:
	if q.etat == Quete.Etat.CACHEE:
		if q.quand.is_valid() and not q.quand.call():
			return
		q.etat = Quete.Etat.EN_COURS if q.donneur.is_empty() else Quete.Etat.PROPOSEE
		q.neuve = true
		if not q.donneur.is_empty():
			_signes[q] = _signe()
		apparue.emit(q)
	if q.etat != Quete.Etat.EN_COURS:
		return
	var avant := q.rang
	while q.rang < q.etapes.size() and q.compte(q.rang) >= q.total(q.rang):
		q.rang += 1
	if q.rang >= q.etapes.size():
		_termine(q)
	elif q.rang != avant:
		etape_finie.emit(q)


func _termine(q: Quete) -> void:
	q.etat = Quete.Etat.FINIE
	q.rang = q.etapes.size() - 1
	if suivie == q:
		suivie = null
	var h := monde.heros
	h.carrure.points += int(q.dons.get("muscle", 0))
	h.competences.points += int(q.dons.get("savoir", 0))
	monde.voisinage.recoit(int(q.dons.get("pieces", 0)))
	finie.emit(q)
	if not q.donneur.is_empty():
		for x in monde.habitants:
			if x.position.distance_to(sol(q.donneur.ou.call())) < 1.0:
				x._joie = 2.5
				x.dit("Merci, mon grand !")


## Un gros point d'exclamation qui tourne.
func _signe() -> Node3D:
	var encre := Color(0.1, 0.07, 0.17)
	var or_ := Color(1.0, 0.8, 0.2)
	var n := Formes.new().cylindre(0.27, 0.15, 0.86, Vector3(0, 0.62, 0), or_, Vector3.ZERO, 10) \
		.boule(Vector3.ONE * 0.19, Vector3(0, -0.08, 0), or_, 10, 6) \
		.cylindre(0.31, 0.31, 0.07, Vector3(0, 1.07, 0), encre, Vector3.ZERO, 10).noeud()
	n.visibility_range_end = 140.0
	n.visible = false
	add_child(n)
	return n


# --- La grande quête ------------------------------------------------------------------

## Son nom, son résumé et ses étapes ([texte, faite]) sur la grande carte. Un monde à part donne la sienne : Monde.grande_quete.
func grande() -> Dictionary:
	if monde.armee:
		return {"nom": "L'armée de NORMA", "resume": "Ils sont des milliers. Tu es en slip. C'est équilibré.", "etapes": [["Balaie toute l'armée", monde.armee.restants == 0]]}
	if monde.mission:
		var e := monde.mission.etape
		var l := []
		for x: Array in [["Parle à Josette, la mairesse", Mission.E.ARRIVEE], ["Casse les caisses de NORMA", Mission.E.CAISSES], ["Rase les baraques grises", Mission.E.BARAQUES], ["Renvoie les renforts", Mission.E.RENFORTS],
				["Fouille les agences du vallon", Mission.E.AGENCES], ["Démolis la fourrière", Mission.E.FOURRIERE], ["Démonte le Tamanorme", Mission.E.BOSS], ["Ramène Chouquette à Josette", Mission.E.RETOUR]]:
			l.append([x[0], e > x[1]])
		return {"nom": "Rendez-nous Chouquette", "resume": "NORMA a confisqué le chaton de mamie Josette. Trop mignon, paraît-il.", "etapes": l}
	var a := monde._antennes
	return {"nom": "Réveiller la plaine", "resume": "La société NORMA range, mesure et repeint le monde en gris. Ibrek sait casser. Ça tombe bien.", "etapes": [
		["Deviens costaud (niveau %d)" % Monde.NIVEAU_MACHINE, monde.niveau >= Monde.NIVEAU_MACHINE or a[0].detruit],
		["Démonte le Tamanorme", monde.machine.vaincue or a[0].detruit],
		["Démolis l'antenne du vallon", a[0].detruit],
		["Ouvre le pont de la Grande Plaine", monde.barrages.plaine_ouverte()],
		["Libère les %d camps de NORMA" % Camps.LIEUX.size(), monde.camps.prochain() == null],
		["Démolis la grande antenne, au pied du réveil", a[1].detruit],
		["Passe la porte de Normopole", monde.ailleurs.has(Mondes.NORMOPOLE)]]}


# --- Les petites quêtes de la carte -----------------------------------------------------

func _place(k: int) -> Callable:
	var p: Array = Monde.PLACES_HABITANTS[k]
	return func() -> Vector3: return Vector3(p[0], 0, p[1])


func _debout(l: Array) -> Array:
	return l.filter(func(b: Batiment) -> bool: return not b.detruit)


## Ce qui se fait dans n'importe quelle région : chatons, caisses rouges.
func _partout() -> void:
	var casse := monde.casse
	ajoute(Quete.new("artifice", "Ne pas taper. Vraiment.", "Les caisses rouges font un très joli bruit. Il doit bien en rester quelques-unes.")
		.apparait(func() -> bool: return casse.combien_de("explosif", Casse.Camp.NORMA) > 0)
		.etape("Fais sauter des caisses rouges", func() -> int: return casse.combien_de("explosif", Casse.Camp.NORMA), 6,
			func() -> Variant: return plus_proche(monde.objets.filter(func(o: Objet) -> bool: return o.explosif and not o._parti)))
		.donne({"pieces": 50}))


## Normopole : la dernière région, et ce qui s'y cache.
func _ville() -> void:
	ajoute(Quete.new("chatons_ville", "Minous du vingtième étage", "Quatre chatons sont montés sur les toits de la ville. La vue leur plaît moins que prévu.")
		.etape("Sauve les chatons de la ville", func() -> int: return monde.chats_sauves, func() -> int: return monde.chats_total, _chat_proche)
		.donne({"pieces": 120, "savoir": 1}))
	_partout()
	ajoute(Quete.new("morneville", "Effacer Morneville", "Une ville entière sans une couleur, cachée derrière une arche, à côté du siège de NORMA. Niveau 35 conseillé.")
		.apparait(func() -> bool: return monde.barrages.lieux[Barrages.B.ESCALIER].ouvert and monde.temps > 45.0)
		.etape("Passe sous l'arche, à droite du siège, et fais tomber Morneville", func() -> bool: return monde.ailleurs.get(Mondes.MORNEVILLE, {}).get("tombee", false), 1, _arche.bind(Mondes.MORNEVILLE))
		.donne({"pieces": 150, "muscle": 2, "savoir": 2}))


func _catalogue() -> void:
	var casse := monde.casse
	var baraques := monde.batiments.filter(func(b: Batiment) -> bool: return b.nom == "la baraque de NORMA")
	ajoute(Quete.new("caisses", "Le grand déballage", "Les caisses de NORMA encombrent la rue. Paulette a failli y laisser une hanche.")
		.donnee_par("Paulette", "NORMA laisse traîner ses caisses partout ! Moi, à mon âge, je les contourne. Toi, mon grand, tu n'as jamais su contourner.", _place(0), Monde.PLACES_HABITANTS[0][2])
		.etape("Casse les caisses de NORMA", func() -> int: return casse.combien_de("caisse", Casse.Camp.NORMA), 8,
			func() -> Variant: return plus_proche(monde.objets.filter(func(o: Objet) -> bool: return o.quoi == "caisse" and not o._parti and o.position.x < Monde.BORD_X)))
		.etape("Rase des baraques grises", func() -> int: return baraques.size() - _debout(baraques).size(), 2,
			func() -> Variant: return plus_proche(_debout(baraques)))
		.donne({"pieces": 40}))

	ajoute(Quete.new("chatons", "Minous en l'air", "Des chatons sont montés sur les toits. Ils ne savent pas redescendre. Le toit, lui, peut.")
		.donnee_par("Simone", "Les petits sont encore perchés sur les toits. Casse un peu dessous, ils descendent en ombrelle. Ne me demande pas où ils les trouvent.", _place(1), Monde.PLACES_HABITANTS[1][2])
		.etape("Sauve des chatons", func() -> int: return monde.chats_sauves, 2, _chat_proche)
		.etape("Sauve tous les autres", func() -> int: return monde.chats_sauves, func() -> int: return monde.chats_total, _chat_proche)
		.donne({"pieces": 80, "savoir": 1}))

	ajoute(Quete.new("sommet", "La plus belle vue", "Yvonne n'est jamais montée au mont Bobo. Il faut que quelqu'un lui raconte.")
		.donnee_par("Yvonne", "Il paraît qu'en haut du mont Bobo, on voit la mer. Monte voir et reviens me raconter. Avec des vrais mots, hein.", _place(2), Monde.PLACES_HABITANTS[2][2])
		.etape("Grimpe au sommet du mont Bobo", func() -> bool: return monde.heros.position.distance_to(Montagne.SOMMET) < 9.0, 1, func() -> Vector3: return chemin(Montagne.SOMMET))
		.etape("Va raconter la vue à Yvonne", func() -> bool: return monde.heros.position.distance_to(sol(_place(2).call())) < PORTEE, 1, func() -> Vector3: return chemin(sol(_place(2).call())))
		.donne({"pieces": 50, "muscle": 1}))

	var b := monde.barrages
	ajoute(Quete.new("pont", "Un pont trop paperassier", "NORMA a muré le pont de la Grande Plaine avec ses propres formulaires. Tous refusés.")
		.apparait(func() -> bool: return b._ferme(Barrages.B.PONT) and (b.lieux[Barrages.B.PONT].annonce or b.lieux[Barrages.B.PONT].outil))
		.etape("Fouille les agences de NORMA, dans le vallon", func() -> int: return 2 if b.lieux[Barrages.B.PONT].outil else 2 - b.agences_debout().size(), 2,
			func() -> Variant: return plus_proche(b.agences_debout()))
		.etape("Tamponne le mur du pont", func() -> bool: return b.lieux[Barrages.B.PONT].ouvert, 1, func() -> Vector3: return b.entree(Barrages.B.PONT))
		.donne({"pieces": 40}))

	var comptoir := func() -> Vector3: return chemin(monde.livraisons.sol(Livraisons.COMPTOIR))
	var livreur := Quete.new("livreur", "Livreur de l'année", "Trois colis fragiles, une planche volante, et la délicatesse d'Ibrek.")
	livreur.apparait(monde.barrages.plaine_ouverte)
	livreur.etape("Va voir la poule, dans la Grande Plaine", func() -> bool: return monde.livraisons.proche() or not livrees.is_empty(), 1, comptoir)
	for k in Livraisons.CATALOGUE.size():
		livreur.etape("Livre : %s" % String(Livraisons.CATALOGUE[k].nom), func() -> bool: return livrees.has(k), 1, comptoir)
	ajoute(livreur.donne({"pieces": 60, "savoir": 1}))

	_partout()

	# Les courses d'abord, la bête ensuite : l'arche ne s'ouvre qu'à ceux qui tiennent debout sur la planche.
	var courses := Quete.new("courses", "Le permis planche", "Deux courses pour apprendre à tenir debout. Et une troisième, pour courir vraiment.")
	courses.apparait(func() -> bool: return monde.barrages.plaine_ouverte() and not monde.heros.planche.verrouillee)
	for k in 2:
		var d := monde.plaine.defis[k]
		courses.etape("Termine la course : %s" % d.nom.to_lower(), func() -> bool: return d.fini, 1, func() -> Vector3: return chemin(d.portes[0].origin))
	ajoute(courses.etape("Passe sous l'arche de la course-poursuite, et reviens entier", func() -> bool: return monde.poursuite_faite, 1, _arche.bind(Mondes.POURSUITE))
		.donne({"pieces": 80, "savoir": 1}))

	ajoute(Quete.new("camps", "Rendez-nous les couleurs", "NORMA a posé ses camps dans la Grande Plaine. Autour, même l'herbe est grise.")
		.apparait(func() -> bool: return monde.barrages.plaine_ouverte() and (monde.niveau >= 4 or monde.heros.position.x > Plaine.X0))
		.etape("Libère les camps de NORMA", func() -> int: return monde.camps.liberes(), Camps.LIEUX.size(),
			func() -> Variant:
				var c := monde.camps.prochain()
				return chemin(c.position) if c else null)
		.donne({"pieces": 60, "savoir": 2}))

	var c := monde.contrees
	var loin := func() -> bool: return monde.heros.position.x > Plaine.X0 + 40.0
	ajoute(Quete.new("lieux", "Voir du pays", "La plaine est bien plus grande qu'elle n'en a l'air. Quand le vent emporte des pétales, il va toujours quelque part.")
		.apparait(func() -> bool: return c.vus.size() > 0)
		.etape("Découvre des lieux", func() -> int: return c.vus.size(), 6, _lieu_proche)
		.etape("Découvre tous les lieux de la région", func() -> int: return c.vus.size(), Contrees.LIEUX.size(), _lieu_proche)
		.donne({"pieces": 100, "savoir": 2}))
	ajoute(Quete.new("reperes", "Trop grand pour nous", "Des livres, une lampe, un réveil. Quelqu'un de très grand les a posés là, et n'est pas revenu les chercher.")
		.apparait(func() -> bool: return c.vus.has("livres") or c.vus.has("lampe") or c.vus.has("reveil"))
		.etape("Grimpe tout en haut des trois objets géants", func() -> int: return c.reperes.pris.count(true), 3,
			func() -> Variant:
				var l := [0, 1, 2].filter(func(k: int) -> bool: return not c.reperes.pris[k]).map(func(k: int) -> Vector3: return Reperes.pied(k))
				l.sort_custom(func(a: Vector3, z: Vector3) -> bool: return a.distance_squared_to(monde.heros.position) < z.distance_squared_to(monde.heros.position))
				return chemin(l[0]) if l else null)
		.donne({"pieces": 80, "muscle": 1}))
	ajoute(Quete.new("labour", "Le pli des champs", "À Velours, on laboure à rebrousse-poil. Sinon, rien ne pousse.")
		.apparait(func() -> bool: return loin.call() and not monde.heros.planche.verrouillee)
		.donnee_par("Marthe", "Mes champs sont repassés, regarde-moi ça. Plus un pli ! C'est NORMA, avec leur rouleau... Je crois que c'était eux. Tu aurais quelque chose qui vole au ras du sol ?", func() -> Vector3: return Vector3(Contrees.MARTHE.x, 0, Contrees.MARTHE.y), Contrees.HABITANTS[0][1])
		.etape("Laboure les champs de velours avec la planche, sur cent", func() -> int: return int(c.part_labouree() * 100.0), 80, c.a_labourer)
		.etape("Retourne voir Marthe", func() -> bool: return monde.heros.position.distance_to(monde.sol_pose(Contrees.MARTHE)) < PORTEE, 1, func() -> Vector3: return monde.sol_pose(Contrees.MARTHE))
		.donne({"pieces": 70, "muscle": 1}))

	# Chutt est un monde à part : la récompense attend le retour en jeu libre, et ne tombe qu'une fois.
	ajoute(Quete.new("chutt", "Chutt, le village qui chuchote", "Là-bas, tout le monde murmure. NORMA a posé des oreilles partout.")
		.apparait(func() -> bool: return monde.temps > 45.0 and not Jeu.cles.has("chutt_payee"))
		.etape("Traverse la Grande Plaine et la grande forêt jusqu'à l'arche, et libère Chutt", func() -> bool: return Jeu.cles.has(VillageChutt.CLE), 1, _arche.bind(Mondes.CHUTT))
		.donne({"pieces": 60, "muscle": 1}))
	finie.connect(func(q: Quete) -> void:
		if q.id == "chutt":
			Jeu.cles["chutt_payee"] = true
			Jeu.enregistre())

	for k in Passages.LIEUX.size():
		_passage(k)


func _lieu_proche() -> Variant:
	var l := monde.contrees.prochain()
	return chemin(sol(Vector3(l[3].x, 0, l[3].y))) if l else null


## L'arche qui mène là, ou rien si l'éditeur l'a retirée.
func _arche(vers: String) -> Variant:
	var p := monde.portail_vers(vers)
	return chemin(p.global_position) if p else null


func _chat_proche() -> Variant:
	var l := monde._chats.filter(func(c: Dictionary) -> bool: return not c.sauve).map(func(c: Dictionary) -> Node3D: return c.noeud)
	if not l.is_empty():
		return plus_proche(l)
	for k in monde.passages.lieux.size():  # Le dernier attend derrière un mur.
		if monde.passages.lieux[k].has("chat") and not monde.passages.lieux[k].ouvert:
			return _entree(k)
	return null


func _entree(k: int) -> Vector3:
	var b: Vector2 = Passages.LIEUX[k].bord
	return chemin(sol(Vector3(b.x, 0, b.y)))


## Un endroit barré devient une quête dès qu'il l'a vu : de quoi passer, le mur, puis le cadeau.
func _passage(k: int) -> void:
	var p := monde.passages
	var fiche: Dictionary = Passages.LIEUX[k]
	var q := Quete.new("passage%d" % k, fiche.nom, "%s, %s. Quelque chose brille derrière." % [fiche.mur, fiche.ou])
	q.apparait(func() -> bool: return p.lieux[k].annonce or p.lieux[k].ouvert, false)
	if fiche.force > 0:
		q.etape("Prends des muscles : Force", func() -> int: return int(fiche.force) if p.lieux[k].ouvert else int(monde.heros.force(monde.niveau)), fiche.force)
	else:
		var cle: Dictionary = Passages.CLES[fiche.cle]
		q.etape(cle.ou, func() -> bool: return p.lieux[k].ouvert or p.peut(k), 1,
			func() -> Variant: return chemin(monde.machine.global_position) if fiche.cle == Passages.Cle.GRIFFE and not monde.machine.vaincue else null)
	q.etape("Casse le passage : %s" % String(fiche.mur).to_lower(), func() -> bool: return p.lieux[k].ouvert, 1, _entree.bind(k))
	q.etape("Prends ce qui brille au fond", func() -> bool: return p.lieux[k].pris, 1, func() -> Vector3: return p.lieux[k].noeud.to_global(Passages.TRESOR))
	ajoute(q.donne({"texte": String(fiche.don).get_slice(" : ", 0)}))


# --- Sauvegarde ------------------------------------------------------------------

func sauve() -> Dictionary:
	var d := {"suivie": suivie.id if suivie else "", "livrees": livrees, "etats": {}}
	for q in liste:
		d.etats[q.id] = [q.etat, q.rang, q.neuve]
	return d


func charge(d: Dictionary) -> void:
	livrees.merge(d.livrees, true)
	for q in liste:
		if not d.etats.has(q.id):
			continue
		var e: Array = d.etats[q.id]
		q.etat = e[0] as Quete.Etat
		q.rang = mini(e[1], q.etapes.size() - 1)
		q.neuve = e[2]
		if q.etat == Quete.Etat.PROPOSEE:
			_signes[q] = _signe()
	suivie = trouve(d.suivie)
