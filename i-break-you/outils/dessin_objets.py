"""Dessine les voitures, caisses et objets de rue, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_objets.py DOSSIER [citadine tacot fourgon caisse lampadaire barriere benne]

Nez vers +Y, Z en haut, en millimètres. Voir modele_objets.py pour la suite.
"""
import math, os, re, sys, json, datetime
OUT = sys.argv[1] + "/project"
PLACES, PARTS = {}, []

def n(v):
    v = round(v, 1)
    return "0" if v == 0 else (f"{v:g} mm")
def poly(pts): return "polygon([" + ", ".join(f"[{n(a)}, {n(b)}]" for a, b in pts) + "])"

class P:
    def __init__(s, nom, titre, coul, mat="1018 steel", fait="stamp then weld then coat"):
        s.nom, s.titre, s.coul, s.mat, s.fait, s.l, s.k = nom, titre, coul, mat, fait, [], 0
        PARTS.append(s)
        s.fichier = f"p{len(PARTS):03}"  # Noms courts : l'assemblage dit qui est qui.
    def _id(s, quoi):
        s.k += 1
        s.l.append(f"  // {quoi}")
        return "f%d" % s.k
    def cote(s, pts, x0, x1, quoi="Vu de côté."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on yz({n(x0)}) {{ p0 = {poly(pts)} }}", f"  {i} = extrude({i}_plan, {n(x1 - x0)})"]; return s
    def face(s, pts, y0, y1, quoi="Vu de face."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on xz({n(-y1)}) {{ p0 = {poly(pts)} }}", f"  {i} = extrude({i}_plan, {n(y1 - y0)})"]; return s
    def plat(s, pts, z0, z1, quoi="Vu de dessus."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on xy({n(z0)}) {{ p0 = {poly(pts)} }}", f"  {i} = extrude({i}_plan, {n(z1 - z0)})"]; return s
    def boite(s, x0, y0, z0, x1, y1, z1, quoi="Un bloc."):
        return s.plat([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], z0, z1, quoi)
    def fuse(s, a, za, b, zb, quoi="Une forme galbée."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_bas on xy({n(za)}) {{ s = {poly(a)} }}", f"  sketch {i}_haut on xy({n(zb)}) {{ s = {poly(b)} }}",
                f"  {i} = loft([{i}_bas, {i}_haut])"]; return s
    def perce_cote(s, pts, quoi="Le passage de roue."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on yz {{ p0 = {poly(pts)} }}", f"  {i} = cut({i}_plan)"]; return s
    def garde_face(s, pts, quoi="La ligne de cassure."):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on xz {{ p0 = {poly(pts)} }}", f"  {i} = cut({i}_plan, outside: true)"]; return s
    def ecrit(s):
        with open(f"{OUT}/{s.fichier}.part.txt", "w") as f:
            m = s.mat if s.mat in ("1018 steel", "6061-T6", "304 stainless") else None
            dens = {"Rubber": 1100, "Glass": 2500, "Pine": 500, "Concrete": 2400, "Straw": 110, "Rubble": 1800}.get(s.mat)
            f.write(f'partdown 3\npart "{s.titre}" {{\n  material "{s.mat}"' + (f" (density: {dens} kg/m3)" if dens else "") +
                    f'\n  color "{s.coul}"\n  made by {s.fait}\n\n' + "\n".join(s.l) +
                    "\n  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n}\n")

def rond(r, k, cy=0, cz=0, a0=None):
    a0 = math.pi / k if a0 is None else a0
    return [(cy + r * math.cos(a0 + i * 2 * math.pi / k), cz + r * math.sin(a0 + i * 2 * math.pi / k)) for i in range(k)]
def octo(w, r, f, c, d=None):
    d = c if d is None else d  # c : coin avant, d : coin arrière
    return [(w, r + d), (w, f - c), (w - c, f), (-w + c, f), (-w, f - c), (-w, r + d), (-w + d, r), (w - d, r)]
def mir(p): return [(-x, y) for x, y in reversed(p)]

NOIR, GOMME, CHROME, VERRE = "#2a2433", "#2b2836", "#d9dde6", "#8fe0f5"
TOLE, SOMBRE = "#e8503f", "#b8382f"

def roues(m, ys, r, x0, x1, jante=CHROME, noms=("ar", "av")):
    for nom, y in zip(noms, ys):
        for c, s in (("g", -1), ("d", 1)):
            a, b = sorted((s * x0, s * x1))
            P(f"{m}_roue{nom}{c}_pneu", "Pneu", GOMME, "Rubber", "mold").cote(rond(r, 12, y, r), a, b, "Le pneu.")
            a, b = sorted((s * (x1 - 30), s * (x1 + 22)))
            j = P(f"{m}_roue{nom}{c}_jante", "Jante", jante)
            j.cote(rond(r * 0.6, 10, y, r), a, b, "Le disque.")
            a, b = sorted((s * (x1 + 10), s * (x1 + 55)))
            j.cote(rond(r * 0.24, 6, y, r), a, b, "Le cabochon.")

def aile(p, y, r, R, x0, x1, bas):
    """Un arc de tôle au-dessus de la roue, des deux côtés."""
    a = [math.pi * k / 6 for k in range(7)]
    arc = [(y + R * math.cos(t), bas + R * math.sin(t)) for t in a] + [(y + r * math.cos(t), bas + r * math.sin(t)) for t in reversed(a)]
    p.cote(arc, x0, x1, "L'aile, au-dessus de la roue.").cote(arc, -x1, -x0, "L'aile d'en face.")

def montant(p, a, b, za, a2, b2, zb, ep=22):
    """Un montant de vitre : il suit l'arête a-b en bas, a2-b2 en haut, à peine en relief."""
    def quad(u, v):
        dx, dy = v[0] - u[0], v[1] - u[1]; l = math.hypot(dx, dy); nx, ny = dy / l, -dx / l
        if nx * (u[0] + v[0]) + ny * ((u[1] + v[1]) / 2 - CY) * 2 < 0: nx, ny = -nx, -ny
        q = [(u[0] + nx * ep, u[1] + ny * ep), (v[0] + nx * ep, v[1] + ny * ep), (v[0] - nx * 60, v[1] - ny * 60), (u[0] - nx * 60, u[1] - ny * 60)]
        s = sum(q[i][0] * q[(i + 1) % 4][1] - q[(i + 1) % 4][0] * q[i][1] for i in range(4))
        return q if s > 0 else q[::-1]
    p.fuse(quad(a, b), za, quad(a2, b2), zb, "Un montant du pare-brise ou de la lunette.")
CY = 0

def cabine(m, bas, zb, haut, zh, toit, zt, bs=()):
    """Vitrage d'un bloc, montants de couleur aux quatre coins, toit posé dessus."""
    global CY
    CY = (bas[0][1] + bas[1][1]) / 2
    P(f"{m}_corps_vitres", "Vitres", VERRE, "Glass", "form").fuse(bas, zb, haut, zh, "Le vitrage, d'un seul bloc.")
    t = P(f"{m}_corps_toit_t", "Toit et montants", TOLE)
    for i, j in ((1, 2), (3, 4), (5, 6), (7, 0)):
        montant(t, bas[i], bas[j], zb, haut[i], haut[j], zh)
    for y0, y1, v0, v1 in bs:
        for s in (1, -1):
            wb, wh = bas[0][0], haut[0][0]
            montant(t, (s * wb, y0), (s * wb, y1), zb, (s * wh, v0), (s * wh, v1), zh)
    t.fuse(toit[0], zh - 10, toit[1], zt, "Le toit bombé.")

def optiques(m, x, y, z, r, k=12):
    """Deux gros phares ronds, façon yeux étonnés."""
    c = P(f"{m}_corps_phares", "Cerclages de phares", CHROME)
    v = P(f"{m}_corps_lampes", "Phares", "#fff3b8", "Glass", "mold")
    p = P(f"{m}_corps_pupilles", "Ampoules", NOIR)
    for s in (1, -1):
        c.face(rond(r, k, s * x, z), y - 140, y + 40, "Le cerclage.")
        v.face(rond(r * 0.8, k, s * x, z), y, y + 62, "Le verre.")
        p.face(rond(r * 0.3, 8, s * x - s * r * 0.18, z + r * 0.1), y, y + 78, "L'ampoule.")

# ---------------------------------------------------------------- La citadine
def citadine():
    m = "citadine"; yr, rr = 1080, 340
    c = P(m + "_corps_caisse_t", "Carrosserie", TOLE)
    c.fuse(octo(770, -1620, 1600, 220), 300, octo(860, -1760, 1740, 280), 600, "Le bas, qui s'élargit.")
    c.fuse(octo(860, -1760, 1740, 280), 600, octo(780, -1640, 1580, 300), 900, "Le haut, qui se resserre.")
    for y in (-yr, yr): c.perce_cote(rond(410, 12, y, rr))
    for y in (-yr, yr): aile(c, y, 400, 470, 780, 925, rr)
    P(m + "_corps_dessous", "Dessous et moteur", NOIR).boite(-560, -1500, 260, 560, 1480, 860, "Le châssis.").boite(-420, 760, 850, 420, 1320, 965, "Le moteur, sous le capot.")
    cabine(m, octo(745, -1540, 640, 330, 260), 890, octo(610, -1180, 210, 200, 200), 1470,
           (octo(650, -1230, 260, 210), octo(500, -1040, 80, 200)), 1585, [(-440, -300, -470, -350)])
    P(m + "_capot_tole_t", "Capot", TOLE).fuse(octo(690, 660, 1560, 230, 60), 895, octo(470, 700, 1330, 200, 60), 1020, "Le capot bombé.")
    P(m + "_capot_bande", "Bande du capot", "#fff6e3").fuse([(-150, 690), (150, 690), (150, 1500), (-150, 1500)], 915, [(-130, 705), (130, 705), (130, 1335), (-130, 1335)], 1034, "Une bande de course, pour y croire.")
    for c_, s in (("g", -1), ("d", 1)):
        def q(w, y0, y1, e0=-30, e1=26):
            p = [(w + e0, y0), (w + e1, y0), (w + e1, y1), (w + e0, y1)]
            return p if s > 0 else mir(p)
        P(f"{m}_corps_seuil{c_}", "Ouverture de porte", NOIR).fuse(q(798, -600, 600, -30, 8), 400, q(860, -600, 600, -30, 8), 600).fuse(q(860, -600, 600, -30, 8), 600, q(788, -600, 600, -30, 8), 870)
        P(f"{m}_porte{c_}_tole_t", "Portière", TOLE).fuse(q(790, -640, 630), 370, q(860, -640, 630), 600, "Le bas de la portière.").fuse(q(860, -640, 630), 600, q(784, -640, 630), 885, "Le haut.")
        h = P(f"{m}_porte{c_}_poignee", "Poignée et rétroviseur", CHROME)
        a, b = sorted((s * 830, s * 905)); h.boite(a, -540, 700, b, -320, 755, "La poignée.")
        a, b = sorted((s * 770, s * 1000)); h.boite(a, 480, 900, b, 590, 1050, "Le rétroviseur.")
    optiques(m, 560, 1640, 740, 185)
    g = P(m + "_corps_calandre", "Calandre", NOIR)
    g.face([(-250, 700), (-300, 640), (-190, 560), (190, 560), (300, 640), (250, 700), (150, 640), (-150, 640)], 1600, 1765, "Un grand sourire.")
    f = P(m + "_corps_feux", "Feux arrière", "#ff4d5e", "Glass", "mold")
    for s in (1, -1):
        f.face(rond(105, 8, s * 600, 720), -1770, -1600, "Un feu rond.")
    for nom, y0, y1, s in (("av", 1700, 1880, 1), ("ar", -1890, -1700, -1)):
        p = P(f"{m}_parechoc{nom}_barre", "Pare-chocs", CHROME)
        yb = y1 if s > 0 else y0; yi = y0 if s > 0 else y1
        pts = [(-900, yi - s * 220), (-900, yi - s * 60), (-700, yb), (700, yb), (900, yi - s * 60), (900, yi - s * 220), (820, yi - s * 220), (660, yi - s * 10), (-660, yi - s * 10), (-820, yi - s * 220)]
        p.plat(pts if s < 0 else pts, 370, 510, "La barre, qui remonte sur les côtés.")
        q = P(f"{m}_parechoc{nom}_plaque", "Plaque", "#fffbe8")
        a, b = sorted((yb - s * 20, yb + s * 24)); q.boite(-230, a, 385, 230, b, 495, "La plaque.")
    roues(m, (-yr, yr), rr, 620, 880)

# ---------------------------------------------------------------- Le fourgon de NORMA
def fourgon():
    m = "fourgon"; yr, rr = (-1350, 1420), 370
    c = P(m + "_corps_bas_t", "Bas de caisse", TOLE)
    c.fuse(octo(900, -2250, 2160, 200, 60), 330, octo(960, -2300, 2260, 240, 60), 700, "Le bas.")
    c.fuse(octo(960, -2300, 2260, 240, 60), 700, octo(940, -2300, 2040, 260, 60), 1180, "Le nez plongeant.")
    for y in yr: c.perce_cote(rond(440, 12, y, rr))
    for y in yr: aile(c, y, 430, 500, 860, 1010, rr)
    P(m + "_corps_dessous", "Dessous", NOIR).boite(-620, -2100, 280, 620, 1950, 1120, "Le châssis.")
    P(m + "_corps_caisson", "Caisson", "#f4f1ea").fuse(octo(955, -2300, 560, 40, 60), 1170, octo(900, -2260, 500, 40, 60), 2260, "Le caisson de livraison.").fuse(octo(900, -2260, 500, 40, 60), 2260, octo(780, -2120, 380, 40, 60), 2370, "Le toit.")
    cabine(m, octo(915, 520, 1960, 260, 20), 1170, octo(810, 440, 1220, 200, 20), 2020,
           (octo(850, 380, 1290, 210, 20), octo(720, 380, 1080, 200, 20)), 2170, [(600, 720, 520, 620)])
    b = P(m + "_corps_bande", "Bande de NORMA", "#ff8a2b")
    for s in (1, -1):
        a = [(s * 900, -2230), (s * 975, -2230), (s * 975, 500), (s * 900, 500)]; a2 = [(s * 890, -2230), (s * 965, -2230), (s * 965, 500), (s * 890, 500)]
        if s < 0: a, a2 = a[::-1], a2[::-1]
        b.fuse(a, 1240, a2, 1400, "La bande de la marque.")
    k = P(m + "_corps_logo", "Colis peint", "#c98f55"); l = P(m + "_corps_scotch", "Scotch du colis", "#ffb03a")
    for s in (1, -1):
        x0, x1 = sorted((s * 860, s * 952))
        k.cote([(-1250, 1520), (-480, 1520), (-480, 2100), (-1250, 2100)], x0, x1, "Le colis de la marque.")
        x0, x1 = sorted((s * 860, s * 966))
        l.cote([(-930, 1520), (-800, 1520), (-800, 2100), (-930, 2100)], x0, x1, "Son scotch.")
    for c_, s in (("g", -1), ("d", 1)):
        def q(w, y0, y1, e0=-30, e1=26):
            p = [(w + e0, y0), (w + e1, y0), (w + e1, y1), (w + e0, y1)]
            return p if s > 0 else mir(p)
        P(f"{m}_corps_seuil{c_}", "Ouverture de porte", NOIR).fuse(q(950, 300, 930, -30, 14), 760, q(938, 300, 930, -30, 14), 1150)
        P(f"{m}_porte{c_}_tole_t", "Portière", TOLE).fuse(q(953, 220, 960, -30, 32), 720, q(938, 220, 960, -30, 32), 1175, "La portière.")
        h = P(f"{m}_porte{c_}_poignee", "Poignée et rétroviseur", NOIR)
        a, b_ = sorted((s * 950, s * 1010)); h.boite(a, 280, 1010, b_, 480, 1065, "La poignée.")
        a, b_ = sorted((s * 930, s * 1130)); h.boite(a, 1130, 1150, b_, 1230, 1480, "Le grand rétroviseur.")
        # Les deux battants arrière.
        x0, x1 = sorted((s * 25, s * 880))
        P(f"{m}_battant{c_}_tole", "Battant arrière", "#e2ddd2").boite(x0, -2350, 560, x1, -2290, 2180, "Le battant.")
        x0, x1 = sorted((s * 70, s * 160))
        h = P(f"{m}_battant{c_}_fer", "Ferrures", NOIR).boite(x0, -2385, 1100, x1, -2330, 1500, "Le levier.")
        x0, x1 = sorted((s * 760, s * 860))
        P(f"{m}_battant{c_}_feu", "Feu arrière", "#ff4d5e", "Glass", "mold").boite(x0, -2385, 700, x1, -2330, 960, "Le feu.")
    P(m + "_corps_soute", "Soute", NOIR).boite(-840, -2312, 600, 840, -2200, 2150, "Le noir de la soute, derrière les battants.")
    optiques(m, 660, 2150, 860, 165)
    g = P(m + "_corps_calandre", "Calandre", NOIR)
    for z in (690, 800, 910): g.boite(-360, 2050, z, 360, 2262, z + 55, "Une lame de la calandre.")
    for nom, s, y in (("av", 1, 2200), ("ar", -1, -2300)):
        a, b_ = sorted((y - s * 120, y + s * 150))
        P(f"{m}_parechoc{nom}_barre", "Pare-chocs", "#6f7386").boite(-960, a, 360, 960, b_, 540, "Un gros pare-chocs.")
    roues(m, yr, rr, 660, 930, "#aab0c0")

# ---------------------------------------------------------------- Le tacot de la plaine
def tacot():
    m = "tacot"; yr, rr = (-1180, 1230), 390; bois, bois2 = "#c98a4b", "#a5682f"
    c = P(m + "_corps_cabine_t", "Cabine", TOLE)
    c.fuse(octo(720, -280, 700, 60, 120), 420, octo(780, -300, 720, 60, 140), 800, "Le bas de la cabine.")
    c.fuse(octo(780, -300, 720, 60, 140), 800, octo(730, -290, 680, 60, 140), 1130, "La ceinture.")
    n_ = P(m + "_corps_nez_t", "Nez", TOLE).fuse(octo(440, 640, 1780, 120, 20), 430, octo(500, 640, 1840, 160, 20), 760, "Le nez.").fuse(octo(500, 640, 1840, 160, 20), 760, octo(420, 640, 1760, 160, 20), 1040, "Les joues du capot.")
    for i, s in enumerate((1, -1)):  # Grosses ailes rondes, à l'ancienne.
        x0, x1 = sorted((s * 440, s * 960))
        for y in yr:
            a = [math.pi * k / 6 for k in range(7)]
            n_.cote([(y + 540 * math.cos(t), rr + 30 + 500 * math.sin(t)) for t in a] + [(y + 430 * math.cos(t), rr + 30 + 425 * math.sin(t)) for t in reversed(a)], x0, x1, "Une grosse aile ronde.")
    P(m + "_corps_dessous", "Châssis", NOIR).boite(-400, -1900, 400, 400, 1700, 600, "Le châssis.").boite(-300, 760, 590, 300, 1600, 1060, "Le moteur.").cote([(-1700, 440), (1600, 440), (1600, 520), (-1700, 520)], -430, 430, "Les longerons.")
    cabine(m, octo(710, -270, 660, 90, 140), 1120, octo(640, -230, 500, 90, 130), 1660,
           (octo(700, -290, 600, 110, 140), octo(540, -170, 420, 110, 130)), 1790, [])
    P(m + "_capot_tole_t", "Capot", TOLE).fuse(octo(440, 660, 1770, 170, 20), 1035, octo(230, 690, 1640, 140, 20), 1180, "Le capot en dos d'âne.")
    P(m + "_capot_bouchon", "Bouchon de radiateur", CHROME).fuse([(-45, 1520), (45, 1520), (45, 1610), (-45, 1610)], 1160, [(-15, 1550), (15, 1550), (15, 1580), (-15, 1580)], 1330, "Le bouchon, tout fier.")
    for c_, s in (("g", -1), ("d", 1)):
        def q(w, y0, y1, e0=-30, e1=26):
            p = [(w + e0, y0), (w + e1, y0), (w + e1, y1), (w + e0, y1)]
            return p if s > 0 else mir(p)
        P(f"{m}_corps_seuil{c_}", "Ouverture de porte", NOIR).fuse(q(752, -60, 560, -30, 8), 620, q(780, -60, 560, -30, 8), 800).fuse(q(780, -60, 560, -30, 8), 800, q(736, -60, 560, -30, 8), 1100)
        P(f"{m}_porte{c_}_tole_t", "Portière", TOLE).fuse(q(746, -110, 610), 580, q(780, -110, 610), 800, "Le bas de la portière.").fuse(q(780, -110, 610), 800, q(732, -110, 610), 1120, "Le haut.")
        a, b_ = sorted((s * 760, s * 835)); P(f"{m}_porte{c_}_poignee", "Poignée", CHROME).boite(a, -40, 930, b_, 140, 985, "La poignée.")
        # Ridelles en bois.
        r = P(f"{m}_ridelle{c_}_planches", "Ridelle", bois, "Pine", "saw then glue")
        x0, x1 = sorted((s * 800, s * 860))
        for z, d in ((800, 0), (1000, 40), (1200, -30)): r.boite(x0, -2020 + d, z, x1, -400 + d / 2, z + 160, "Une planche.")
        r = P(f"{m}_ridelle{c_}_poteaux", "Poteaux", bois2, "Pine", "saw")
        x0, x1 = sorted((s * 850, s * 915))
        for y in (-1900, -1230, -560): r.boite(x0, y, 740, x1, y + 110, 1440, "Un poteau.")
    r = P(m + "_hayon_planches", "Hayon", bois, "Pine", "saw then glue")
    for z, d in ((800, 0), (1000, 25), (1200, -20)): r.boite(-790 + d, -2090, z, 790 + d, -2030, z + 160, "Une planche.")
    r = P(m + "_hayon_poteaux", "Poteaux du hayon", bois2, "Pine", "saw")
    for x in (-600, 490): r.boite(x, -2140, 740, x + 110, -2080, 1400, "Un poteau.")
    P(m + "_corps_plateau", "Plateau", bois2, "Pine", "saw then glue").boite(-860, -2060, 720, 860, -360, 800, "Le plancher de la benne.")
    P(m + "_corps_fond", "Cloison", bois2, "Pine", "saw").boite(-790, -400, 790, 790, -340, 1300, "La cloison, derrière la cabine.")
    paille, lien = "#f2cf5b", "#c4683a"
    for nom, x0, y0, z0, x1, y1, z1 in (("a", -700, -1950, 800, 60, -1000, 1330), ("b", 110, -1700, 800, 720, -560, 1290), ("c", -560, -1500, 1330, 420, -760, 1800)):
        P(f"{m}_botte{nom}_paille", "Botte de paille", paille, "Straw", "form").plat(octo((x1 - x0) / 2, y0, y1, 70) and [(a + (x0 + x1) / 2, b) for a, b in octo((x1 - x0) / 2, y0, y1, 70)], z0, z1, "La botte.")
        l = P(f"{m}_botte{nom}_ficelle", "Ficelle", lien, "Straw", "form")
        L = y1 - y0
        for f_ in (0.25, 0.68): l.boite(x0 - 14, y0 + L * f_, z0 + 5, x1 + 14, y0 + L * f_ + 60, z1 + 14, "Une ficelle.")
    optiques(m, 690, 1640, 960, 170)
    g = P(m + "_corps_calandre", "Calandre", CHROME)
    g.face([(-300, 500), (300, 500), (360, 700), (300, 1000), (-300, 1000), (-360, 700)], 1780, 1870, "Le cadre.")
    g = P(m + "_corps_lames", "Lames de calandre", NOIR)
    for x in (-220, -80, 60): g.boite(x - 0, 1850, 560, x + 100, 1890, 950, "Une fente.")
    p = P(m + "_parechocav_barre", "Pare-chocs", bois2, "Pine", "saw").boite(-900, 1930, 420, 900, 2030, 590, "Une poutre en guise de pare-chocs.")
    p.boite(-330, 1700, 450, -230, 1940, 540, "Son support.").boite(230, 1700, 450, 330, 1940, 540, "Son support.")
    roues(m, yr, rr, 600, 900, "#fff1cf")

# ---------------------------------------------------------------- La caisse en bois
def caisse():
    m = "caisse"; b, c, d = "#e6a55a", "#d18f45", "#a8662e"; H, e = 550, 45
    def panneau(nom, place, decal):
        """Trois planches inégales, deux montants et une écharpe. place(u, v, w) -> x, y, z."""
        pl = P(f"{m}_{nom}_planches", "Planches", b, "Pine", "saw"); pc = P(f"{m}_{nom}_planche", "Planche du milieu", c, "Pine", "saw")
        fr = P(f"{m}_{nom}_cadre", "Cadre", d, "Pine", "saw then glue")
        def bloc(p, u0, v0, w0, u1, v1, w1, quoi):
            q = [place(u0, v0, w0), place(u1, v1, w1)]
            a = [min(q[0][i], q[1][i]) for i in range(3)]; z = [max(q[0][i], q[1][i]) for i in range(3)]
            p.boite(*a, *z, quoi)
        for k, (u0, u1) in enumerate(((-505, -180), (-165, 170), (185, 505))):
            bloc(pc if k == 1 else pl, u0, -500 + decal[k], 0, u1, 500 + decal[(k + 1) % 3], e, "Une planche.")
        for v in (-545, 415): bloc(fr, -545, v, e - 5, 545, v + 130, e + 48, "Une traverse.")
        return fr
    F = 500
    f = panneau("avant", lambda u, v, w: (u, F + w, v + H), (10, -14, 6)); f.face([(-500, 200), (-380, 130), (500, 880), (400, 960)], F + 5, F + e + 34, "L'écharpe.")
    f = panneau("arriere", lambda u, v, w: (u, -F - w, v + H), (-8, 12, -12)); f.face([(-500, 200), (-380, 130), (500, 880), (400, 960)], -F - e - 34, -F - 5, "L'écharpe.")
    f = panneau("droite", lambda u, v, w: (F + w, u, v + H), (4, -10, 14)); f.cote([(-500, 200), (-380, 130), (500, 880), (400, 960)], F + 5, F + e + 34, "L'écharpe.")
    f = panneau("gauche", lambda u, v, w: (-F - w, u, v + H), (12, 0, -10)); f.cote([(-500, 200), (-380, 130), (500, 880), (400, 960)], -F - e - 34, -F - 5, "L'écharpe.")
    panneau("dessus", lambda u, v, w: (u, v, 1050 + w), (0, 8, -8))

# ---------------------------------------------------------------- Le lampadaire
def lampadaire():
    m = "lampadaire"; fer, fer2 = "#3f4a6b", "#2f3752"
    p = P(m + "_mat_fut", "Fût", fer, "1018 steel", "cast then coat")
    p.fuse(rond(105, 8), 380, rond(60, 8), 4250, "Le fût, plus fin en haut.")
    b = P(m + "_mat_pied", "Pied", fer2, "1018 steel", "cast then coat").plat(rond(290, 8), 0, 120, "Le socle.").fuse(rond(235, 8), 120, rond(130, 8), 560, "Le pied évasé.")
    b.plat(rond(120, 8), 1500, 1590, "Une bague.").plat(rond(105, 8), 3560, 3650, "Une bague.")
    b.cote([(-30, 4130), (-30, 4330), (180, 4560), (560, 4640), (860, 4560), (820, 4470), (560, 4540), (230, 4460), (50, 4270), (50, 4130)], -45, 45, "La crosse.")
    b.cote([(20, 3820), (30, 3960), (520, 4560), (580, 4500)], -28, 28, "La jambe de force.")
    L = 780
    t = P(m + "_tete_chapeau", "Chapeau", fer, "1018 steel", "spin then coat")
    r = lambda q: [(a, b_ + L) for a, b_ in rond(q, 8)]
    t.fuse(r(330), 4170, r(110), 4430, "Le chapeau.").plat(r(60), 4420, 4540, "L'attache.").plat(r(340), 4130, 4175, "Le rebord.")
    P(m + "_tete_globe", "Globe", "#fff0a8", "Glass", "form").fuse(r(150), 3850, r(265), 4000, "Le bas du globe.").fuse(r(265), 4000, r(250), 4140, "Le haut du globe.")

# ---------------------------------------------------------------- La barrière de NORMA
def barriere():
    m = "barriere"; be, be2 = "#c9c8d1", "#b3b1be"
    prof = [(-540, 0), (540, 0), (540, 150), (330, 420), (210, 1130), (-210, 1130), (-330, 420), (-540, 150)]
    cas = [(-1700, None), (-560, [(-560, 0), (-700, 330), (-480, 610), (-640, 900), (-520, 1130)]), (560, [(560, 0), (430, 300), (690, 560), (520, 860), (640, 1130)]), (1700, None)]
    def bord(i): return cas[i][1] or [(cas[i][0], 0), (cas[i][0], 1130)]
    for i, nom in enumerate("abc"):
        g, d = bord(i), bord(i + 1)
        P(f"{m}_bloc{nom}_beton", "Bloc de béton", be, "Concrete", "cast").cote(prof, -1700, 1700, "Le profil évasé.").garde_face([(x, z - (1 if z == 0 else 0) + (1 if z == 1130 else 0)) for x, z in g] [::-1] + [(x, z - (1 if z == 0 else 0) + (1 if z == 1130 else 0)) for x, z in d])
    o, w = "#ff8a2b", "#fff6e3"
    a = P(m + "_lisse_orange", "Lisse, orange", o, "Pine", "saw then coat"); b = P(m + "_lisse_blanc", "Lisse, blanc", w, "Pine", "saw then coat")
    for k in range(8):
        x = -1640 + k * 410; pen = 90
        (a if k % 2 == 0 else b).face([(x + (0 if k == 0 else -pen), 1230), (x + 410 + (0 if k == 7 else -pen), 1230), (x + 410 + (0 if k == 7 else pen), 1500), (x + (0 if k == 0 else pen), 1500)], -45, 45, "Une rayure en biais.")
    p = P(m + "_lisse_pieds", "Pieds de la lisse", "#4b4d63")
    for x in (-1150, 1050): p.boite(x, -80, 1100, x + 100, 80, 1420, "Un pied.")
    P(m + "_lampe_socle", "Socle de la lampe", "#4b4d63").plat([(x + 1400, y) for x, y in rond(120, 8)], 1495, 1570, "Le socle.")
    P(m + "_lampe_globe", "Lampe de chantier", "#ffd23c", "Glass", "mold").fuse([(x + 1400, y) for x, y in rond(115, 8)], 1565, [(x + 1400, y) for x, y in rond(60, 8)], 1790, "La lampe.")

# ---------------------------------------------------------------- La benne à gravats
def benne():
    m = "benne"; v, v2, rouille = "#3f9b7f", "#2d7862", "#b5714a"
    cote_ = [(-1450, 180), (1450, 180), (1800, 1050), (1800, 1650), (-1800, 1650), (-1800, 1050)]
    for nom, s in (("avant", 1), ("arriere", -1)):
        y0, y1 = sorted((s * 860, s * 920))
        P(f"{m}_{nom}_tole", "Flanc", v).face(cote_, y0, y1, "Le flanc.")
        r = P(f"{m}_{nom}_nervures", "Nervures", v2)
        y0, y1 = sorted((s * 900, s * 985))
        for x in (-1080, -390, 280, 960): r.face([(x, 240), (x + 120, 240), (x + 120, 1560), (x, 1560)], y0, y1, "Une nervure.")
        r.boite(-1850, min(s * 850, s * 1010), 1600, 1850, max(s * 850, s * 1010), 1740, "Le rebord.")
        for x in (-1500, 1400): r.face(rond(80, 8, x + 50, 1180), min(s * 900, s * 1090), max(s * 900, s * 1090), "Un tourillon de levage.")
    for nom, s in (("gauche", -1), ("droite", 1)):
        pts = [(s * 1390, 180), (s * 1450, 180), (s * 1800, 1050), (s * 1800, 1650), (s * 1740, 1650), (s * 1740, 1060)]
        P(f"{m}_{nom}_tole", "Bout incliné", v).face(pts if s > 0 else pts[::-1], -870, 870, "Le bout.")
        P(f"{m}_{nom}_rebord", "Rebord", v2).boite(min(s * 1710, s * 1870), -870, 1600, max(s * 1710, s * 1870), 870, 1740, "Le rebord.")
    P(m + "_fond_tole", "Fond", v2).boite(-1420, -870, 120, 1420, 870, 200, "Le fond.").boite(-1300, -700, 0, -1150, 700, 130, "Un patin.").boite(1150, -700, 0, 1300, 700, 130, "Un patin.")
    P(m + "_tas_gravats", "Gravats", "#a79c97", "Rubble", "cut").fuse(octo(1700, -850, 850, 200), 1300, octo(1000, -500, 520, 260), 1980, "Le tas.")
    k = P(m + "_blocs_beton", "Bloc de béton", "#cfcad0", "Concrete", "cast")
    k.fuse([(-900, -420), (-250, -560), (-120, 60), (-800, 200)], 1650, [(-820, -330), (-330, -440), (-230, 0), (-740, 110)], 2230, "Un morceau de mur.")
    P(m + "_briques_rouge", "Briques", "#d9664a", "Concrete", "cast").fuse([(250, -200), (800, -60), (700, 330), (150, 190)], 1600, [(300, -170), (790, -40), (700, 290), (210, 170)], 2170, "Un pan de briques.")
    b = P(m + "_poutre_bois", "Poutre", "#c98a4b", "Pine", "saw").face([(500, 1500), (650, 1420), (1500, 2380), (1370, 2470)], 330, 480, "Une poutre qui dépasse.")

MODELES = {"citadine": (citadine, "Citadine", -6300, 3400), "tacot": (tacot, "Tacot de la plaine", -3200, 3400), "fourgon": (fourgon, "Fourgon de livraison", 300, 3400),
           "caisse": (caisse, "Caisse", 3000, 3400), "lampadaire": (lampadaire, "Lampadaire", 5000, 3400),
           "barriere": (barriere, "Barrière", -4500, -1500), "benne": (benne, "Benne", 1000, -1500)}
os.makedirs(OUT, exist_ok=True)
for f in os.listdir(OUT):
    if f.endswith(".part.txt"): os.remove(f"{OUT}/{f}")
seuls = sys.argv[2:] or list(MODELES)
for m in seuls: MODELES[m][0]()
for p in PARTS: p.ecrit()
with open(OUT + "/main.asm.txt", "w") as f:
    f.write('partdown 3\nassembly "Voitures et caisses du jeu" {\n')
    for p in PARTS: f.write(f'  use {p.nom} = part("{p.fichier}.part")\n')
    for m in seuls:
        _, _, x, y = MODELES[m]
        f.write(f"  frame ici_{m} = place(origin: [{n(x)}, {n(y)}, 0], z: [0, 0, 1], x: [1, 0, 0])\n")
        for p in PARTS:
            if p.nom.startswith(m + "_"): f.write(f"  joint pose_{p.nom} = fixed(ici_{m}, {p.nom}.repere, same_way: true)\n")
    f.write("}\n")
print(len(PARTS), "pièces")
