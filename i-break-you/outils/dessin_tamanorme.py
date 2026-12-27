"""Dessine le Tamanorme, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_tamanorme.py DOSSIER

Nez vers +Y, Z en haut, en millimètres, grandeur nature : 4,6 m de long, sans la trompe ni la queue.
Chaque pièce est dessinée autour de sa propre articulation, celle de machine.gd ; l'assemblage la pose.
Voir modele_tamanorme.py pour la suite.
"""
import math, os, sys
D = sys.argv[1] + "/project/"
GRIS, PALE, FONCE, SOMBRE = "#708ad1", "#92a8e0", "#5468a8", "#3d3666"
CREME, ORANGE, ROUILLE, PLUMEAU = "#fff2cc", "#ff8c1f", "#d9661a", "#ff5ca3"
NOIR, ACIER, GOMME, CARTON = "#1c1a28", "#b9c0d4", "#2b2836", "#c98f55"
MECHES = ["#f03d8c", PLUMEAU, "#ff7ab5", "#ff9cc8"]
MATIERES = {**{c: ("Nylon", 1150, "mold") for c in MECHES}, GOMME: ("Rubber", 1100, "mold"), CARTON: ("Cardboard", 200, "cut then glue")}
PIECES = []


def n(v):
    v = round(v, 1)
    return "0" if v == 0 else f"{v:g} mm"


def poly(pts):
    return "polygon([" + ", ".join(f"[{n(a)}, {n(b)}]" for a, b in pts) + "])"


class P:
    """Une pièce d'une seule couleur. Son nom commence par l'os qui la porte : OS_partie."""
    def __init__(s, nom, titre, coul):
        s.nom, s.titre, s.coul, s.l, s.k = nom, titre, coul, [], 0
        PIECES.append(s)

    def _id(s, quoi):
        s.k += 1
        s.l.append(f"  // {quoi}")
        return f"f{s.k}"

    def _pousse(s, plan, pts, de, long, quoi):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on {plan}({n(de)}) {{ p0 = {poly(pts)} }}", f"  {i} = extrude({i}_plan, {n(long)})"]
        return s

    def cote(s, pts, x0, x1, quoi="Vu de côté."):
        x0, x1 = sorted((x0, x1))
        return s._pousse("yz", pts, x0, x1 - x0, quoi)

    def face(s, pts, y0, y1, quoi="Vu de face."):
        y0, y1 = sorted((y0, y1))
        return s._pousse("xz", pts, -y1, y1 - y0, quoi)

    def plat(s, pts, z0, z1, quoi="Vu de dessus."):
        return s._pousse("xy", pts, z0, z1 - z0, quoi)

    def boite(s, x0, y0, z0, x1, y1, z1, quoi="Un bloc."):
        x0, x1 = sorted((x0, x1)); y0, y1 = sorted((y0, y1))
        return s.plat([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], z0, z1, quoi)

    def coque(s, axe, etapes, quoi="Une forme galbée."):
        """Tôles tendues d'un contour au suivant : [(position le long de l'axe, contour), ...]."""
        i = s._id(quoi)
        plan, sens = {"x": ("yz", 1), "y": ("xz", -1), "z": ("xy", 1)}[axe]
        for k, (pos, pts) in enumerate(etapes):
            s.l.append(f"  sketch {i}_{k} on {plan}({n(sens * pos)}) {{ s = {poly(pts)} }}")
        for k in range(len(etapes) - 1):
            s.l.append(f"  {i}_tole{k} = loft([{i}_{k}, {i}_{k + 1}])")
        return s

    def garde_cote(s, pts, quoi="La découpe, vue de côté."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on yz {{ p0 = {poly(pts)} }}", f"  {i} = cut({i}_plan, outside: true)"]
        return s

    def texte(s):
        mat, dens, fait = MATIERES.get(s.coul, ("1018 steel", None, "stamp then weld then coat"))
        return (f'partdown 3\npart "{s.titre}" {{\n  material "{mat}"' + (f" (density: {dens} kg/m3)" if dens else "") +
                f'\n  color "{s.coul}"\n  made by {fait}\n\n' + "\n".join(s.l) +
                "\n  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n}\n")


def rond(r, k, cx=0, cy=0, a0=None):
    a0 = math.pi / k if a0 is None else a0
    return [(cx + r * math.cos(a0 + i * 2 * math.pi / k), cy + r * math.sin(a0 + i * 2 * math.pi / k)) for i in range(k)]


def oct_(w, z0, z1, c, cx=0):
    """Rectangle à coins coupés à 45° : d'une étape à l'autre, les tôles restent planes."""
    return [(cx + w, z0 + c), (cx + w, z1 - c), (cx + w - c, z1), (cx - w + c, z1), (cx - w, z1 - c), (cx - w, z0 + c), (cx - w + c, z0), (cx + w - c, z0)]


def etoile(r, creux, k, cx=0, cy=0, a0=0.0):
    """Le tour d'un plumeau : des mèches en pointe."""
    return [(cx + q * math.cos(a0 + i * math.pi / k), cy + q * math.sin(a0 + i * math.pi / k)) for i in range(2 * k) for q in [r if i % 2 == 0 else r * creux]]


def boulon(p, x, y, z, s):
    p.cote(rond(55, 6, y, z), x, x + s * 45, "Un gros boulon.")


# ------------------------------------------------------------------ La caisse : le corps du tamanoir
def caisse():
    c = P("caisse_coque", "Coque", GRIS)
    c.coque("y", [(2050, oct_(560, -330, 480, 230)), (1650, oct_(930, -620, 800, 330)), (1000, oct_(1130, -760, 960, 380)), (-1000, oct_(1130, -760, 960, 380)),
                  (-1650, oct_(960, -640, 860, 340)), (-2080, oct_(580, -300, 640, 240))], "Le dos rond, du cou à la queue.")
    # La rayure du tamanoir, en écharpe sur l'épaule : une bague découpée de biais.
    def biais(a, b): return [(a + 520, -900), (b + 520, -900), (b - 420, 1100), (a - 420, 1100)]
    P("caisse_lisere", "Liseré de la rayure", CREME).face(oct_(1152, -780, 982, 384), 995, -995, "Une bague autour du corps.").garde_cote(biais(120, 760))
    P("caisse_rayure", "Rayure de tamanoir", SOMBRE).face(oct_(1172, -800, 1002, 388), 995, -995, "Une bague, un peu plus large.").garde_cote(biais(230, 650))
    v = P("caisse_ventre", "Châssis", SOMBRE)
    v.coque("y", [(1500, oct_(560, -980, -600, 90)), (1100, oct_(780, -1080, -600, 90)), (-1500, oct_(780, -1080, -600, 90)), (-1900, oct_(620, -960, -560, 90))], "Le châssis, sous le ventre.")
    v.face(oct_(1080, -480, -80, 110), 1320, 880, "L'axe des épaules, qui se voit une fois les pattes arrachées.")
    v.plat(rond(560, 10, 0, -350), 930, 1040, "L'embase de la cuve.")
    v.face(rond(330, 10, 0, 350), -2220, -2040, "L'embase de la queue.")
    v.cote(rond(150, 8, -1400, -1280), -1180, 1180, "L'essieu.")
    for s in (1, -1):
        for k in range(3):
            v.cote([(-560 - k * 190, -180), (-450 - k * 190, -180), (-380 - k * 190, 330), (-490 - k * 190, 330)], s * 1080, s * 1150, "Une ouïe d'aération.")
    f = P("caisse_ailes", "Garde-boue", FONCE)
    for s in (1, -1):
        a = [math.pi * (0.08 + 0.84 * k / 6) for k in range(7)]
        f.cote([(-1400 + 930 * math.cos(t), -1280 + 900 * math.sin(t)) for t in a] + [(-1400 + 800 * math.cos(t), -1280 + 790 * math.sin(t)) for t in reversed(a)], s * 1010, s * 1530, "Le garde-boue.")
        f.cote([(-1620, -700), (-1180, -700), (-1250, -330), (-1550, -330)], s * 1000, s * 1260, "Sa jambe de force.")
    p = P("caisse_parechoc", "Pare-chocs arrière", ORANGE)
    p.plat([(-1180, -1900), (-860, -2260), (860, -2260), (1180, -1900), (1050, -1900), (800, -2130), (-800, -2130), (-1050, -1900)], -760, -470, "Une barre qui remonte sur les côtés.")
    b = P("caisse_bandes", "Bandes réfléchissantes", CREME)
    for x in (-660, -220, 220, 660):
        b.face([(x - 130, -765), (x + 10, -765), (x + 130, -465), (x - 10, -465)], -2275, -2150, "Une bande en biais.")
    r = P("caisse_feux", "Feux arrière", "#ff4d5e")
    for s in (1, -1): r.face(rond(130, 8, s * 640, 60), -2060, -1600, "Un feu rond.")
    k_ = P("caisse_boulons", "Boulons", CREME)
    for s in (1, -1):
        for y, z in ((-860, 500), (-300, 500), (-300, -330)): boulon(k_, s * 1125, y, z, s)
    # Câbles arrachés, cachés tant que la pièce est en place.
    for i, (nom, coul) in enumerate((("rouge", "#e63333"), ("vert", "#33b366"), ("jaune", "#f2cc33"))):
        q = P("caisse_cable" + nom, "Câbles", coul)
        for j in range(i, 5, 3):
            x = -260 + j * 130
            q.coque("z", [(1030, rond(42, 5, x, -350 - 90 * (j % 2))), (1290, rond(42, 5, x * 1.7, -350 - 200 * (j % 2)))], "Un câble arraché.")
            q.coque("y", [(-2210, rond(42, 5, x * 0.7, 350 + 70 * (j % 2))), (-2440, rond(42, 5, x * 1.3, 350 + 150 * (j % 2)))], "Un câble arraché.")


def roue():
    P("roue_pneu", "Pneu", GOMME).coque("x", [(-190, rond(600, 12)), (-120, rond(720, 12)), (120, rond(720, 12)), (190, rond(600, 12))], "Le pneu.")
    P("roue_jante", "Jante", ORANGE).cote(rond(430, 10), -215, 215, "La jante.")
    P("roue_moyeu", "Moyeu", CREME).cote([(-90, -400), (90, -400), (90, 400), (-90, 400)], -240, 240, "Une barre, pour voir la roue tourner.").cote(rond(170, 6), -275, 275, "Le moyeu.")


# ------------------------------------------------------------------ La tête : un fonctionnaire fatigué
def tete():
    c = P("tete_crane", "Crâne", PALE)
    c.coque("y", [(-260, oct_(430, -300, 420, 190)), (120, oct_(640, -430, 640, 270)), (560, oct_(590, -400, 590, 250)), (1080, oct_(330, -300, 260, 150))], "Un crâne long, qui file vers la trompe.")
    P("tete_museau", "Collier du museau", SOMBRE).face(rond(400, 10, 0, -20), 1010, 1170, "Le collier où s'accroche la trompe.").face(rond(300, 10, 0, -20), 1160, 1230, "L'embout.")
    o = P("tete_oreilles", "Oreilles", GRIS)
    i_ = P("tete_pavillons", "Pavillons", PLUMEAU)
    for s in (1, -1):
        def e(pts): return pts if s > 0 else [(-x, z) for x, z in reversed(pts)]
        o.face(e([(300, 480), (560, 420), (900, 760), (860, 1040), (640, 1070), (380, 800)]), -170, -30, "Une oreille ronde.")
        i_.face(e([(430, 600), (560, 560), (790, 790), (755, 940), (640, 950), (480, 770)]), -40, 0, "Le dedans de l'oreille.")
    b = P("tete_orbites", "Orbites", SOMBRE)
    y = P("tete_yeux", "Yeux", "#fffbe0")
    p = P("tete_pupilles", "Pupilles", NOIR)
    l = P("tete_paupieres", "Paupières", GRIS)
    for s in (1, -1):
        x = s * 385
        b.coque("y", [(400, rond(330, 10, x, 470)), (800, rond(310, 10, x, 470))], "Le tour de l'œil.")
        y.face(rond(262, 10, x, 470), 700, 870, "Un gros œil rond.")
        p.face(rond(105, 8, x - s * 55, 430), 860, 905, "La pupille.")
        l.face([(x - 295, 560), (x + 295, 560), (x + 270, 690), (x + 140, 795), (x - 140, 795), (x - 270, 690)], 640, 930, "Une paupière lourde : le règlement l'a épuisé.")
    s_ = P("tete_sourcils", "Sourcils", SOMBRE)
    s_.face([(90, 790), (130, 690), (760, 870), (720, 970)], 600, 900, "Un sourcil réprobateur.").face([(-720, 970), (-760, 870), (-130, 690), (-90, 790)], 600, 900, "L'autre.")
    P("tete_embase", "Embase du gyrophare", SOMBRE).plat(rond(250, 8, 0, 250), 580, 690, "L'embase du gyrophare.")


def gyro():
    P("gyro_globe", "Gyrophare", ORANGE).coque("z", [(-110, rond(190, 8)), (60, rond(180, 8)), (160, rond(90, 8))], "Le globe.")
    P("gyro_reflet", "Réflecteur", "#ffe566").boite(-205, -55, -60, 205, 55, 50, "Le réflecteur, qui tourne.")


# ------------------------------------------------------------------ La trompe : quatre soufflets emboîtés
def trompe(k):
    m = f"trompe{k + 1}"; r = 355 - 38 * k
    P(m + "_bague", "Bague", ORANGE).face(rond(r + 60, 10), -70, 80, "La bague qui serre le soufflet.")
    s = P(m + "_soufflet", "Soufflet", CREME if k % 2 else PALE)
    e = [(-40, rond(r - 30, 10))]
    for i in range(3):
        a = 60 + i * 215; q = r - 12 * i
        e += [(a + 70, rond(q + 25, 10)), (a + 150, rond(q + 25, 10)), (a + 215, rond(q - 45, 10))]
    s.coque("y", e, "Un soufflet en accordéon.")
    if k == 0: return
    if k == 3:
        h = P(m + "_suceur", "Suceur", SOMBRE)
        h.coque("y", [(600, oct_(250, -150, 170, 60)), (800, oct_(640, -190, 190, 60)), (1010, oct_(720, -190, 130, 60))], "Le suceur, large comme une bouche.")
        P(m + "_levre", "Lèvre", ORANGE).face(oct_(760, -215, 155, 70), 985, 1050, "La lèvre du suceur.")
        P(m + "_gueule", "Gueule", NOIR).face(oct_(640, -140, 80, 50), 1040, 1062, "Le noir du dedans.")
        b = P(m + "_poils", "Poils de brosse", PLUMEAU)
        for i in range(6):
            x = -575 + i * 230
            b.coque("z", [(-360, oct_(58, 690, 960, 20, x)), (-180, oct_(85, 720, 960, 20, x))], "Une touffe de poils.")


# ------------------------------------------------------------------ La queue : un plumeau
def queue():
    P("queue_bras", "Bras de la queue", ORANGE).face(rond(250, 8), -150, 60, "L'articulation.").coque("y", [(-140, rond(170, 8)), (-900, rond(120, 8, 0, 40))], "Le manche.")
    P("queue_virole", "Virole", SOMBRE).face(rond(215, 8, 0, 25), -640, -520, "La virole.").face(rond(260, 8, 0, 45), -1010, -840, "Le collier du plumeau.")
    for k in range(4):  # Quatre étages de mèches, en quinconce, qui remontent vers le ciel.
        r = [700, 930, 900, 640][k]; y = -900 - k * 470; z = 60 + k * 120; a = (k % 2) * math.pi / 9
        P(f"queue_meches{k + 1}", "Mèches du plumeau", MECHES[k]).coque("y", [
            (y, etoile(r * 0.36, 0.72, 9, 0, z, a)), (y - 330, etoile(r, 0.72, 9, 0, z + 70, a)), (y - 700, etoile(r * (0.5 if k < 3 else 0.12), 0.72, 9, 0, z + 190, a))], "Un étage de mèches.")


# ------------------------------------------------------------------ La cuve à colis
def cuve():
    c = P("cuve_tole", "Cuve", CREME)
    def o(ap): return rond(ap / math.cos(math.pi / 8), 8, 0, 720)
    c.coque("y", [(1010, o(400)), (860, o(700)), (760, o(750)), (-860, o(750)), (-960, o(700)), (-1110, o(400))], "Une citerne couchée, aux bouts bombés.")
    h = P("cuve_cercles", "Cerclages", ORANGE)
    for y in (700, -800): h.face(o(790), y - 75, y + 75, "Un cerclage.")
    b = P("cuve_berceau", "Berceau", SOMBRE)
    b.coque("z", [(-60, oct_(600, -760, 660, 60)), (260, oct_(480, -700, 600, 60))], "Le berceau, posé sur le dos.")
    for y in (-560, 460): b.face([(-740, 100), (740, 100), (640, 330), (-640, 330)], y - 70, y + 70, "Une traverse du berceau.")
    t = P("cuve_tremie", "Trémie", ORANGE)
    def d(r, y): return rond(r, 8, 0, y)
    t.coque("z", [(1330, d(560, 130)), (1560, d(430, 230)), (1720, d(430, 290)), (1900, d(560, 360))], "La trémie des colis, penchée vers l'avant.")
    P("cuve_col", "Col de la trémie", ROUILLE).plat(d(605, 365), 1890, 1960, "Le rebord.").plat(d(470, 260), 1600, 1680, "La bague du col.")
    P("cuve_trou", "Fond de la trémie", NOIR).plat(d(480, 365), 1950, 1972, "Le noir du dedans.")
    # Un colis coincé, qui dépasse.
    P("cuve_colis", "Colis coincé", CARTON).coque("z", [(1900, oct_(235, 180, 620, 6, -60)), (2380, oct_(235, 260, 700, 6, 20))], "Un colis coincé dans la trémie.")
    P("cuve_scotch", "Scotch du colis", CREME).coque("z", [(1900, oct_(60, 172, 628, 4, -60)), (2392, oct_(60, 252, 708, 4, 20))], "Son scotch.")
    m = P("cuve_cadran", "Manomètre", SOMBRE).face(rond(230, 10, 0, 800), -1170, -1000, "Le tour du manomètre.")
    P("cuve_verre", "Cadran", "#fffbe0").face(rond(175, 10, 0, 800), -1190, -1150, "Le cadran.")
    P("cuve_aiguille", "Aiguille", "#ff4d5e").face([(-25, 740), (25, 740), (120, 930), (90, 945)], -1206, -1180, "L'aiguille, dans le rouge.")


# ------------------------------------------------------------------ Une patte et ses griffes
def patte(cote, s):
    m = "patte" + cote; x = s * 70
    def e(pts): return pts if s > 0 else [(-a, b) for a, b in reversed(pts)]
    P(m + "_epaule", "Épaule", ORANGE).coque("x", [(-300, rond(300, 8)), (-160, rond(470, 8)), (200, rond(470, 8)), (380, rond(260, 8))] if s > 0 else [(-380, rond(260, 8)), (-200, rond(470, 8)), (160, rond(470, 8)), (300, rond(300, 8))], "L'épaule, ronde comme une rotule.")
    P(m + "_axe", "Axe", SOMBRE).cote(rond(150, 6), s * 330, s * 430, "La tête de l'axe.")
    def r(w, y0, y1, c): return [(x + a, b) for a, b in oct_(w, y0, y1, c)]
    P(m + "_bras", "Bras", GRIS).coque("z", [(-880, r(300, -300, 300, 100)), (-560, r(400, -390, 380, 130)), (-160, r(330, -330, 330, 110))], "Un gros avant-bras.")
    v = P(m + "_verin", "Vérin", ACIER)
    v.plat([(x + a, b) for a, b in rond(75, 6, 0, 440)], -900, -260, "La tige du vérin.")
    P(m + "_corpsverin", "Corps du vérin", SOMBRE).plat([(x + a, b) for a, b in rond(120, 6, 0, 440)], -640, -210, "Le corps du vérin.")
    P(m + "_manchette", "Manchette", CREME).coque("z", [(-1040, r(400, -400, 470, 120)), (-860, r(360, -360, 430, 120))], "La manchette.")
    P(m + "_main", "Main", SOMBRE).coque("z", [(-1690, r(430, -400, 520, 90)), (-1500, r(460, -430, 580, 120)), (-1030, r(330, -330, 400, 100))], "Une main large comme un tampon officiel.")
    g = P(m + "_griffes", "Griffes", CREME)
    for i in range(3):
        a = x + (i - 1) * 280
        g.cote([(470, -1600), (720, -1590), (900, -1620), (1130, -1700), (1010, -1440), (780, -1290), (470, -1270)], a - 85, a + 85, "Une griffe recourbée, pour gratter les trottoirs.")


# ------------------------------------------------------------------ Le noyau : ce qu'il y avait dedans
def noyau():
    P("noyau_disque", "Coque du noyau", CREME).coque("z", [(140, rond(680, 12)), (240, rond(760, 12)), (420, rond(720, 12)), (510, rond(560, 12))], "Un petit aspirateur rond.")
    P("noyau_jonc", "Pare-chocs du noyau", ORANGE).plat(rond(800, 12), 210, 320, "Le pare-chocs.")
    v = P("noyau_roues", "Roulettes", GOMME)
    for s in (1, -1): v.cote(rond(170, 8, 0, 170), s * 480, s * 620, "Une roulette.")
    P("noyau_bouton", "Bouton", "#ff4d5e").plat(rond(110, 8, 0, -330), 505, 560, "Le bouton d'arrêt. Personne n'ose.")
    t = P("noyau_tete", "Petite tête", PALE)
    t.coque("y", [(-190, oct_(230, 480, 860, 110)), (100, oct_(330, 460, 960, 150)), (420, oct_(200, 500, 760, 100))], "La tête, en tout petit.")
    t.coque("y", [(410, rond(130, 8, 0, 610)), (760, rond(80, 8, 0, 500))], "Une trompe de bébé.")
    P("noyau_nez", "Bout du nez", ORANGE).face(rond(105, 8, 0, 497), 740, 810, "Le bout du nez.")
    o = P("noyau_oreilles", "Petites oreilles", GRIS)
    y = P("noyau_yeux", "Grands yeux", "#ffffff"); p = P("noyau_pupilles", "Pupilles", NOIR)
    for s in (1, -1):
        o.face([(s * 180 + a, b) for a, b in rond(130, 8, s * 90, 980)], -60, 40, "Une oreille ronde.")
        y.face(rond(140, 10, s * 155, 800), 250, 400, "Un œil immense : il est en stage.")
        p.face(rond(70, 8, s * 135, 790), 395, 420, "La pupille.")
    q = P("noyau_toupet", "Petit plumeau", PLUMEAU)
    q.coque("y", [(-620, etoile(90, 0.7, 7, 0, 480)), (-830, etoile(230, 0.7, 7, 0, 560)), (-1080, etoile(40, 0.7, 7, 0, 660))], "Un tout petit plumeau.")


caisse(); roue(); tete(); gyro(); queue(); cuve(); patte("g", -1); patte("d", 1); noyau()
for k in range(4): trompe(k)

# Les articulations, comme dans machine.gd : [x, avant, haut], le corps à 2 m du sol.
A = 2000
POSES = {"caisse": (0, 0, A), "roue": (1300, -1400, A - 1280), "tete": (0, 1950, A + 300), "gyro": (0, 2200, A + 1080), "queue": (0, -2050, A + 350),
         "cuve": (0, -350, A + 1000), "patteg": (-1250, 1100, A - 250), "patted": (1250, 1100, A - 250), "noyau": (3600, 0, 0)}
os.makedirs(D, exist_ok=True)
for f in os.listdir(D):
    if f.endswith(".part.txt"): os.remove(D + f)
a = 'partdown 3\nassembly "Le Tamanorme" {\n'
for p in PIECES:
    open(D + p.nom + ".part.txt", "w").write(p.texte())
    a += f'  use {p.nom} = part("{p.nom}.part")\n'
cadres = {o: (q, 0.0) for o, q in POSES.items()}
y, z, pente = 1950 + 1150, A + 280, 0.0
for k in range(4):  # La trompe retombe un peu plus à chaque soufflet.
    pente -= 0.3
    cadres[f"trompe{k + 1}"] = ((0, y, z), pente)
    y += 720 * math.cos(pente); z += 720 * math.sin(pente)
for o, ((x, y, z), t) in cadres.items():
    a += f"  frame ici_{o} = place(origin: [{n(x)}, {n(y)}, {n(z)}], z: [0, {-math.sin(t):.5f}, {math.cos(t):.5f}], x: [1, 0, 0])\n"
a += f"  use autre_pneu = part(\"roue_pneu.part\")\n  use autre_jante = part(\"roue_jante.part\")\n  use autre_moyeu = part(\"roue_moyeu.part\")\n  frame ici_autre = place(origin: [-1300 mm, -1400 mm, {n(A - 1280)}], z: [0, 0, 1], x: [1, 0, 0])\n"
for p in PIECES: a += f"  joint pose_{p.nom} = fixed(ici_{p.nom.split('_')[0]}, {p.nom}.repere, same_way: true)\n"
for q in ("pneu", "jante", "moyeu"): a += f"  joint pose_autre_{q} = fixed(ici_autre, autre_{q}.repere, same_way: true)\n"
open(D + "main.asm.txt", "w").write(a + "}\n")
print(len(PIECES), "pièces")
