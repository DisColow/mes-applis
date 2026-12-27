"""Écrit les pièces de l'automate et leur assemblage (Partdown) pour 3D Builds. Millimètres, Z en haut, il regarde vers -Y."""
import math, os, sys, json
D = sys.argv[1]
JEU = len(sys.argv) > 2  # version du jeu : boules à facettes, et pas de logements que personne ne verra
PEAU, CLAIR, FONCE = "#ffbd8a", "#ffcfa8", "#f0a878"
LAITON, ACIER, CUIR = "#ffc93c", "#8d97ab", "#804a33"
SLIP, BLEU, BLANC, POIL = "#f21f33", "#1a73f2", "#fffaec", "#5c241f"
MAT = {PEAU: "6061-T6", CLAIR: "6061-T6", FONCE: "6061-T6", LAITON: "360 brass", ACIER: "304 stainless"}
def n(v): return ("%.2f" % v).rstrip("0").rstrip(".") + " mm" if abs(v) > 1e-6 else "0"
def p(*v): return "[" + ", ".join(n(x) for x in v) + "]"
def ov(cx, cy, a, b, k=12, e=2.0, dep=0.5):
    r = []
    for i in range(k):
        t = 2 * math.pi * (i + dep) / k
        c, s = math.cos(t), math.sin(t)
        r.append((cx + a * math.copysign(abs(c) ** (2 / e), c), cy + b * math.copysign(abs(s) ** (2 / e), s)))
    return r
def rc(cx, cy, l, h, c=0):
    x, y = l / 2, h / 2
    if not c: return [(cx-x, cy-y), (cx+x, cy-y), (cx+x, cy+y), (cx-x, cy+y)]
    return [(cx-x+c,cy-y),(cx+x-c,cy-y),(cx+x,cy-y+c),(cx+x,cy+y-c),(cx+x-c,cy+y),(cx-x+c,cy+y),(cx-x,cy+y-c),(cx-x,cy-y+c)]

class Piece:
    def __init__(s, nom, titre, coul, comment=""):
        s.nom, s.titre, s.coul, s.l, s.k, s.cadres = nom, titre, coul, [], 0, []
        PIECES[nom] = s
        if comment: s.l.append("  // " + comment)
    def _s(s, plan, pos, forme):
        s.k += 1
        q = {"xy": 1, "yz": 1, "xz": -1}[plan] * pos
        s.l.append("  sketch plan_%d on %s { f = %s }" % (s.k, plan + ("(%s)" % n(q) if abs(q) > 1e-6 else ""), forme))
        return "plan_%d" % s.k
    def coque(s, plan, secs, note=""):
        """Tôles tendues entre des contours : [(position, points), ...]"""
        if note: s.l.append("  // " + note)
        ks = [s._s(plan, z, "polygon([" + ", ".join(p(*q) for q in pts) + "])") for z, pts in secs]
        for a, b in zip(ks, ks[1:]):
            s.l.append("  tole_%s = loft([%s, %s])" % (b[5:], a, b))
        return s
    def tube(s, plan, a, b, c, r, note="", ote=False, cotes=0):
        if note: s.l.append("  // " + note)
        if JEU and ote: return s
        if JEU and not cotes: cotes = 10
        f = "circle(r: %s, center: %s)" % (n(r), p(*c)) if not cotes else "move(ngon(%d, across: %s), by: %s)" % (cotes, n(2 * r), p(*c))
        return s._ext(plan, a, b, f, ote)
    def plaque(s, plan, a, b, pts, note="", ote=False):
        if note: s.l.append("  // " + note)
        return s._ext(plan, a, b, "polygon([" + ", ".join(p(*q) for q in pts) + "])" if isinstance(pts, list) else pts, ote)
    def _ext(s, plan, a, b, f, ote):
        a, b = min(a, b), max(a, b)
        if plan == "xz": k = s._s(plan, b, f)      # pousse vers -Y
        else: k = s._s(plan, a, f)
        if ote:
            k2 = s.l.pop(); s.k -= 1               # cut descend depuis le plan : partir du haut
            k = s._s(plan, a if plan == "xz" else b, f)
            s.l.append("  vide_%s = cut(%s, depth: %s)" % (k[5:], k, n(b - a)))
        else:
            s.l.append("  corps_%s = extrude(%s, %s)" % (k[5:], k, n(b - a)))
        return s
    def boule(s, c, r, note="", ote=False):
        if note: s.l.append("  // " + note)
        x, y, z = c
        if JEU and ote: return s
        if JEU:
            return s.coque("xy", [(z + r * math.sin(a), ov(x, y, r * math.cos(a), r * math.cos(a), 12)) for a in (-1.25, -0.72, -0.24, 0.24, 0.72, 1.25)])
        k = s._s("xz", y, "path([0, %s], arc([0, %s], through: [%s, %s]))" % (n(z - r), n(z + r), n(r), n(z)))
        at = "" if abs(x) < 1e-6 else ", at: " + n(x)
        if at:  # le contour doit être du côté de l'axe
            s.l[-1] = s.l[-1].replace("path([0,", "path([%s," % n(x)).replace("arc([0,", "arc([%s," % n(x)).replace("through: [%s," % n(r), "through: [%s," % n(x + r))
        s.l.append(("  creux_%s = cut(%s, axis: y%s)" if ote else "  boule_%s = revolve(%s, axis: y%s)") % (k[5:], k, at))
        return s
    def cadre(s, nom, o, z=(0, 0, 1), x=(1, 0, 0)):
        s.cadres.append("  frame %s = place(origin: %s, z: [%s], x: [%s])" % (nom, p(*o), ", ".join(map(str, z)), ", ".join(map(str, x))))
        return s
    def texte(s):
        m = MAT.get(s.coul, "PA12")
        fab = "  made by form then drill\n  or made by print(process: \"SLM\")" if m == "6061-T6" else "  made by machine\n  or made by cast" if m in ("360 brass", "304 stainless") else "  made by print(process: \"SLS\")\n  or made by mold"
        return 'partdown 3\npart "%s" {\n  material "%s"\n  color "%s"\n%s\n\n%s\n\n  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n%s\n}\n' % (s.titre, m, s.coul, fab, "\n".join(s.l), "\n".join(s.cadres))
PIECES = {}
P = Piece
AX = dict(z=(1, 0, 0), x=(0, 0, 1))
AXM = dict(z=(-1, 0, 0), x=(0, 0, 1))

# ---------------------------------------------------------------- bassin (origine : entre les hanches)
# Quatre pièces mobiles : le sacrum au centre, une aile par jambe qui monte et descend, et le ventre pris entre
# deux rotules. Un vérin par flanc relie chaque aile au torse.
HX, PX, LZ, VZ = 168, 34, 112, 128   # hanche ; axe des ailes ; rotule du bas du dos ; du bas du dos à la taille
FX, FB, FH = 296, (25, 40), (25, 132)  # vérin de flanc : attaches sur l'aile et sur le torse
b = P("bassin_sacrum", "Sacrum", ACIER, "Il porte les axes des deux ailes et la rotule du bas du dos.")
for y in (-176, 152): b.plaque("xz", y, y + 24, rc(0, 0, 124, 112, 20))
b.plaque("xy", -56, -44, rc(0, 0, 90, 340)).plaque("xy", 50, 64, rc(0, 0, 120, 350)).tube("xy", 60, 100, (0, 0), 86, cotes=12)
b.plaque("xy", 97, 108, rc(0, 0, 70, 400)).boule((0, 0, LZ), 86, "Le logement du bas du dos.", True)
for x in (PX, -PX): b.tube("xz", -190, 190, (x, 0), 13, "Le trou d'un axe.", True, cotes=8)
b.cadre("dos", (0, 0, LZ)).cadre("aile_g", (PX, 0, 0), z=(0, 1, 0), x=(1, 0, 0)).cadre("aile_d", (-PX, 0, 0), z=(0, 1, 0), x=(-1, 0, 0))
b = P("bassin_slip", "Slip, partie centrale", SLIP)
for y0, y1 in ((-200, -178), (178, 200)): b.plaque("xz", y0, y1, [(-34, -112), (34, -112), (52, -40), (52, 84), (-52, 84), (-52, -40)])
b.plaque("xy", -112, -92, rc(0, 0, 68, 400, 12))
for x in (PX, -PX): b.tube("xz", -205, 205, (x, 0), 13, "", True, cotes=8)
b = P("bassin_axe", "Axes des ailes", LAITON)
for x in (PX, -PX):
    b.tube("xz", -204, 204, (x, 0), 12, cotes=8)
    for y in (-212, 202): b.tube("xz", y, y + 10, (x, 0), 15 if x > 0 else 15, cotes=6)
P("bassin_ceinture", "Ceinture", CUIR).coque("xy", [(104, ov(0, 0, 258, 210)), (150, ov(0, 0, 252, 204))]).plaque("xy", 104, 150, ov(0, 0, 226, 180), "Creuse : le ventre y plonge.", True)
P("bassin_boucle", "Boucle de ceinture", LAITON).plaque("xz", -230, -200, rc(0, 127, 120, 74, 14)).plaque("xz", -232, -218, rc(0, 127, 70, 34, 6), "", True)

# ailes du bassin (origine : leur axe, d'avant en arrière)
q = P("hanche_coque", "Aile du bassin", SLIP, "Elle monte et descend avec sa jambe : c'est elle qui fait rouler les hanches.")
q.coque("xy", [(-62, ov(128-PX, 8, 46, 56)), (-20, ov(158-PX, 4, 88, 112)), (38, ov(168-PX, 0, 94, 182, e=2.6)), (84, ov(144-PX, 0, 64, 166, e=2.6))])
q.boule((HX-PX, 0, 0), 98, "Le logement de la hanche.", True).boule((-PX, 0, LZ), 104, "La place de la rotule du dos quand l'aile descend.", True).plaque("xy", -70, 60, rc(20, 0, 60, 296), "Le passage du bras.", True)
q.cadre("hanche", (HX-PX, 0, 0), **AX).cadre("axe", (0, 0, 0), z=(0, 1, 0), x=(1, 0, 0)).cadre("verin", (FX-PX, *FB), **AX)
P("hanche_fesse", "Fesse", SLIP, "Du rebond, pour l'arrière-train.").coque("xz", [(120, ov(140-PX, 12, 72, 68, 10)), (196, ov(140-PX, 14, 64, 58, 10)), (222, ov(140-PX, 16, 40, 34, 10))])
q = P("hanche_bras", "Bras de l'aile", ACIER).tube("xz", -146, 146, (0, 0), 23, cotes=10)
for y in (-146, 108): q.plaque("xz", y, y + 38, rc(48, 0, 92, 30))
q.tube("xz", -150, 150, (0, 0), 13, "L'axe passe dedans.", True, cotes=8)
q = P("hanche_attache", "Attache du vérin de flanc", LAITON).tube("yz", 224, FX - PX - 26, FB, 24, cotes=8).tube("yz", FX - PX - 20, FX - PX + 22, FB, 11, cotes=8)

# ventre (origine : la rotule du bas du dos)
v = P("ventre_rotule", "Rotule du bas du dos", ACIER, "Le dos plie à deux endroits : ici, et à la taille.").boule((0, 0, 0), 84).tube("xy", 60, 96, (0, 0), 60, cotes=10).tube("xy", 34, 60, (0, 0), 72, cotes=12)
v.tube("xy", 70, 112, (0, 0), 98, cotes=12).boule((0, 0, VZ), 94, "Le logement de la taille.", True).cadre("taille", (0, 0, VZ))
P("ventre_soufflet", "Soufflet", LAITON).coque("xy", [(38, ov(0, 0, 176, 140)), (52, ov(0, 0, 192, 156)), (66, ov(0, 0, 176, 140))]).tube("xy", 30, 70, (0, 0), 99, "", True, cotes=12)
P("ventre_coque", "Ventre", PEAU, "L'anneau de peau entre la ceinture et le torse.").coque("xy", [(66, ov(0, 0, 192, 156)), (104, ov(0, -4, 216, 178)), (138, ov(0, -2, 196, 160)), (152, ov(0, 0, 150, 122))]).tube("xy", 60, 160, (0, 0), 99, "", True, cotes=12)

# ---------------------------------------------------------------- torse (origine : la rotule de la taille)
SX, SZ = 512, 540
t = P("torse_rotule", "Rotule de la taille", ACIER, "Grosse rotule : il se penche, se cambre et vrille autour d'elle.")
t.boule((0, 0, 0), 92).tube("xy", 20, 80, (0, 0), 70, cotes=12)
t = P("torse_coque", "Coque du torse", PEAU, "Tout ce qui grossit avec la résistance.")
t.coque("xy", [(46, ov(0, 0, 196, 162)), (210, ov(0, -8, 300, 222, e=2.4)), (400, ov(0, -8, 405, 285, e=2.6)), (545, ov(0, 0, 420, 268, e=2.6)), (640, ov(0, 0, 230, 175))])
t.boule((0, -10, 720), 100, "La place de la rotule du cou.", True).tube("xz", 150, 300, (0, 400), 24, "Le passage de la clé.", True)
for x in (SX, -SX): t.boule((x, 0, SZ), 113, "La place de la noix.", True)
t.cadre("epaule_g", (SX, 0, SZ), **AX).cadre("epaule_d", (-SX, 0, SZ), **AXM).cadre("cou", (0, -10, 720)).cadre("cle", (0, 335, 400), z=(0, 1, 0), x=(1, 0, 0)).cadre("cape", (0, 322, 285), **AX).cadre("flanc_g", (FX, *FH), **AX).cadre("flanc_d", (-FX, *FH), **AXM)
q = P("torse_attaches", "Attaches des vérins de flanc", LAITON)
for x in (-1, 1):
    for a, c, y in ((232, FX - 17, 26), (FX - 20, FX + 22, 11)): a, c = sorted((x * a, x * c)); q.tube("yz", a, c, FH, y, cotes=8)
q = P("torse_pecs", "Pectoraux", CLAIR)
for x in (-1, 1): q.coque("xz", [(y, [(x*u*k + x*(1-k)*180, v*k + (1-k)*430) for u, v in ((14, 505), (14, 345), (70, 318), (250, 330), (345, 385), (372, 470), (330, 520))][::x]) for y, k in ((-205, 1.0), (-292, 0.97), (-326, 0.74))])
for x in (-1, 1):
    for z, y in ((235, -208), (150, -170)): q.coque("xz", [(y + 25, rc(72*x, z, 122, 76, 20)), (y - 38, rc(70*x, z, 92, 48, 14))])
P("torse_coeur", "Petit cœur", "#ff4d6b").plaque("xz", -336, -318, [(200, 385), (244, 429), (244, 453), (224, 465), (200, 447), (176, 465), (156, 453), (156, 429)])
P("torse_col", "Collier du cou", LAITON).tube("xy", 630, 732, (0, -10), 138, cotes=16).boule((0, -10, 720), 100, "Le logement du cou.", True)
q = P("torse_cardans", "Coupelles des épaules", ACIER)
for x in (-1, 1):
    a, c = sorted((x * 380, x * 466)); q.tube("yz", a, c, (0, SZ), 118, cotes=16); q.boule((x * SX, 0, SZ), 113, "", True)
P("torse_palier", "Palier de la clé", LAITON).tube("xz", 235, 335, (0, 400), 62, cotes=12).tube("xz", 235, 335, (0, 400), 23, "L'arbre de la clé tourne dedans.", True)
P("cle", "Clé de remontage", LAITON, "Elle se remonte quand il arme un coup.").tube("xz", -90, 130, (0, 0), 20).plaque("xz", 92, 124,
  ("move(ngon(10, across: 158 mm), by: [98 mm, 0]) + move(ngon(10, across: 158 mm), by: [-98 mm, 0]) + rect(120 mm, 60 mm) - move(ngon(8, across: 74 mm), by: [104 mm, 0]) - move(ngon(8, across: 74 mm), by: [-104 mm, 0])" if JEU else "ellipse(170 mm, 150 mm, center: [98 mm, 0]) + ellipse(170 mm, 150 mm, center: [-98 mm, 0]) + rect(120 mm, 60 mm) - circle(r: 38 mm, center: [104 mm, 0]) - circle(r: 38 mm, center: [-104 mm, 0])")).cadre("axe", (0, 0, 0), z=(0, 1, 0), x=(1, 0, 0))

# ---------------------------------------------------------------- serviette en guise de cape
c = P("torse_noeud", "Serviette nouée", BLEU, "La serviette passe sur les épaules.")
c.coque("xy", [(552, ov(0, 22, 432, 292, e=2.6)), (652, ov(0, 10, 262, 205))]).tube("xy", 552, 652, (0, -10), 139, "", True)
for x in (SX, -SX): c.boule((x, 0, SZ), 114, "", True)
c.plaque("yz", -315, 315, [(285, 302), (322, 302), (316, 600), (252, 604)], "Le premier pan, percé pour la clé.")
c.tube("xz", 240, 330, (0, 400), 64, "", True)
def pan(nom, titre, l, h):
    w = P(nom, titre, BLEU).plaque("xz", -11, 11, [(-l, -4), (l, -4), (l + 14, -h + 12), (-l - 14, -h + 12)])
    w.tube("yz", -l, l, (0, 0), 14, "La charnière.", cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("suite", (0, 0, -h), **AX)
pan("cape2", "Deuxième pan", 322, 225); pan("cape3", "Troisième pan", 336, 225); pan("cape4", "Dernier pan", 350, 190)
P("cape4_bande", "Liseré", BLANC).plaque("xz", -15, 15, rc(0, -196, 746, 52)).cadre("x0", (0, 0, 0))

# ---------------------------------------------------------------- tête (origine : la rotule du cou)
P("tete_rotule", "Rotule du cou", ACIER).boule((0, 0, 0), 97)
JAW = (0, 0, 172)
t = P("tete_crane", "Crâne", PEAU, "Front bas : il n'y a pas grand-chose à protéger.")
t.coque("xy", [(70, ov(0, 58, 105, 66, 10)), (158, ov(0, 58, 118, 70, 10))])
t.coque("xy", [(155, ov(0, -35, 208, 196, e=3.2)), (270, ov(0, -35, 215, 202, e=3.2)), (400, ov(0, -28, 205, 190, e=3.2)), (462, ov(0, -20, 185, 165, e=3))])
t.cadre("machoire", JAW, **AX).cadre("sourcil", (0, -245, 372)).cadre("regard", (0, -262, 290))
q = P("tete_details", "Nez et oreilles", FONCE)
q.coque("xz", [(-215, rc(0, 222, 86, 90, 16)), (-300, rc(0, 214, 104, 86, 22)), (-318, rc(0, 212, 70, 54, 14))])
for x in (-1, 1): a, c = sorted((x * 195, x * 262)); q.coque("yz", [(a, ov(10, 285, 58, 66, 8) if x > 0 else ov(10, 285, 42, 50, 8)), (c, ov(10, 285, 42, 50, 8) if x > 0 else ov(10, 285, 58, 66, 8))])
q = P("tete_yeux", "Yeux", BLANC)
for x in (-1, 1): q.plaque("xz", -258, -200, rc(82 * x, 290, 122, 112, 26))
q = P("tete_axes", "Axes de la mâchoire", LAITON)
for x in (-1, 1): a, c = sorted((x * 190, x * 268)); q.tube("yz", a, c, (0, 172), 24, cotes=10)
q = P("tete_cheveux", "Cheveux", POIL)
q.coque("xy", [(440, ov(0, -20, 212, 196, e=3.2)), (505, ov(0, -14, 196, 176, e=3))]).coque("xy", [(495, ov(10, -70, 75, 70, 8)), (560, ov(35, -105, 52, 46, 8)), (610, ov(75, -120, 16, 14, 8))])
q = P("sourcil", "Monosourcil", POIL).coque("xz", [(-10, rc(0, 0, 400, 66, 14)), (-52, rc(0, 0, 368, 46, 12))]); q.l.append("  // Il coulisse et bascule : c'est toute son humeur.")
q = P("pupilles", "Pupilles", "#14101a")
for x in (-1, 1): q.plaque("xz", -14, 0, rc(82 * x, 0, 52, 62, 14))
m = P("machoire", "Mâchoire", FONCE, "Mâchoire de casse-noix, articulée devant les oreilles.")
m.coque("xy", [(-142, ov(0, -165, 178, 114, e=3)), (-98, ov(0, -160, 232, 140, e=3.2)), (-22, ov(0, -158, 238, 142, e=3.2))])
m.coque("xy", [(-88, ov(0, -158, 175, 92, e=3)), (-20, ov(0, -158, 200, 112, e=3))]); m.l[-2:] = [m.l[-2], "  bouche = cut(loft: [%s, %s])" % ("plan_%d" % (m.k - 1), "plan_%d" % m.k)]
for x in (-1, 1): a, c = sorted((x * 219, x * 244)); m.plaque("yz", a, c, [(-110, -120), (-20, -100), (38, -20), (38, 22), (20, 38), (-20, 38), (-60, 0), (-120, -22)], "La patte qui tourne sur son axe."); m.tube("yz", a, c, (0, 0), 25.5, "", True, cotes=10)
m.boule((0, 0, -JAW[2]), 126, "La rotule du cou passe derrière.", True)
m.cadre("axe", (0, 0, 0), **AX)
P("machoire_dents", "Dents du bas", BLANC).plaque("xz", -280, -262, rc(0, -26, 290, 60, 8))
P("machoire_fond", "Fond de la bouche", "#7a1326").plaque("xy", -86, -74, ov(0, -158, 176, 92, e=3)).boule((0, 0, -JAW[2]), 126, "", True)

# ---------------------------------------------------------------- bras (origine : l'épaule)
UA, FA = 380, 340
P("bras_rotule", "Noix de l'épaule", LAITON, "Elle tourne d'avant en arrière dans la coupelle ; le bras s'écarte sur elle.").boule((0, 0, 0), 110).cadre("axe", (0, 0, 0), **AX).cadre("ecart", (0, 0, 0), z=(0, 1, 0), x=(0, 0, 1))
def chape(q, z, r, e0, e1, jour):
    for x in (-1, 1):
        a, c = sorted((x * e0, x * e1))
        q.plaque("yz", a, c, [(-r, z + jour), (-r, z - 0.4*r), (-0.45*r, z - r), (0.45*r, z - r), (r, z - 0.4*r), (r, z + jour)], "Une joue de la chape.")
        q.tube("yz", a, c, (0, z), 21, "", True, cotes=10)
    q.plaque("xy", z + jour - 4, z + jour + 28, rc(0, 0, 2 * e1, 2 * r, 14))
def langue(q, z0, r, e, bas):
    q.plaque("yz", -e, e, [(-r, bas), (r, bas), (r, z0 + 0.4*r), (0.45*r, z0 + r), (-0.45*r, z0 + r), (-r, z0 + 0.4*r)], "La languette, prise entre les deux joues.")
    q.tube("yz", -e, e, (0, z0), 21, "", True, cotes=10)
def axe(nom, titre, x):
    q = P(nom, titre, LAITON).tube("yz", -x, x, (0, 0), 20, cotes=10)
    for s in (-1, 1): a, c = sorted((s * x, s * (x + 14))); q.tube("yz", a, c, (0, 0), 32, cotes=6)
VB = (110, 118, -105); VBb = (110, 108, 8)
q = P("bras_os", "Os du bras", ACIER, "L'os porte la chape du coude et l'attache du vérin.")
q.tube("xy", -300, -80, (0, 0), 44, cotes=10); q.boule((0, 0, 0), 112, "La coupelle posée sur la noix.", True); chape(q, -UA, 50, 40, 62, 72)
q.plaque("yz", 60, 84, [(-20, -150), (-20, -90), (VB[1]-12, -78), (VB[1]+26, -92), (VB[1]+26, -122), (VB[1]-12, -134)], "L'attache du vérin."); q.plaque("xy", -150, -113, rc(40, 0, 88, 40))
q.tube("yz", 62, 132, VB[1:], 12, "Le tourillon du vérin.", cotes=8).cadre("ecart", (0, 0, 0), z=(0, 1, 0), x=(0, 0, 1)).cadre("coude", (0, 0, -UA), **AX).cadre("verin", VB, **AX)
q = P("bras_epaule", "Épaulière", PEAU).coque("xy", [(132, ov(48, 0, 74, 80)), (66, ov(42, 0, 138, 146)), (-60, ov(34, 0, 142, 148)), (-140, ov(20, 0, 96, 100))][::-1])
q.plaque("xy", -160, 150, rc(-160, 0, 310, 400), "Dégagée du côté de la coupelle.", True).boule((0, 0, 0), 113, "", True).tube("xy", -160, -60, (0, 0), 45, "", True, cotes=10)
q.plaque("xy", -160, -66, rc(80, 90, 60, 180), "Le passage du vérin.", True)
q = P("biceps", "Biceps", CLAIR, "Tout ce qui grossit avec la force.")
q.coque("xy", [(-300, ov(-4, -8, 70, 66)), (-245, ov(-8, -26, 98, 104)), (-185, ov(-8, -28, 102, 112)), (-128, ov(-6, -14, 76, 80))]).tube("xy", -310, -110, (0, 0), 45, "", True, cotes=10).plaque("xy", -310, -110, rc(110, 60, 60, 260), "", True)
P("verin_bras", "Corps du vérin du bras", ACIER).tube("xy", -232, -22, (0, 0), 25, cotes=8).tube("xy", -240, -214, (0, 0), 31, cotes=8).tube("yz", -17, 17, (0, 0), 27, cotes=8).tube("yz", -17, 17, (0, 0), 13, "", True, cotes=8).tube("xy", -241, -40, (0, 0), 14.5, "", True, cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("fut", (0, 0, 0))
P("tige_bras", "Tige du vérin du bras", LAITON).tube("xy", 10, 228, (0, 0), 14, cotes=8).tube("yz", -17, 17, (0, 0), 27, cotes=8).tube("yz", -17, 17, (0, 0), 13, "", True, cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("fut", (0, 0, 0))

q = P("avbras_os", "Os de l'avant-bras", ACIER); langue(q, 0, 48, 37, -92)
q.tube("xy", -322, -80, (0, 0), 40, cotes=10).boule((0, 0, -FA), 54, "Le logement du poignet.", True)
q.plaque("yz", 62, 84, [(30, -125), (VBb[1]+22, -20), (VBb[1]+22, 24), (VBb[1]-16, 30), (20, -80)], "Le levier que pousse le vérin."); q.plaque("xy", -125, -84, rc(42, 25, 84, 44))
q.tube("yz", 64, 132, VBb[1:], 12, "Le tourillon du vérin.", cotes=8).cadre("coude", (0, 0, 0), **AX).cadre("poignet", (0, 0, -FA), **AX).cadre("verin", VBb, **AX)
q = P("avbras_coque", "Coque de l'avant-bras", PEAU).coque("xy", [(-245, ov(0, 0, 104, 100)), (-150, ov(0, 0, 124, 118)), (-88, ov(0, 0, 90, 86))]).tube("xy", -250, -80, (0, 0), 41, "", True, cotes=10)
q.plaque("xy", -135, -80, rc(72, 60, 40, 180), "", True).plaque("xy", -135, -80, rc(25, 25, 100, 50), "", True).plaque("xy", -100, -80, rc(0, 0, 78, 100), "", True)
P("avbras_manchette", "Bracelet de cuir", CUIR).coque("xy", [(-300, ov(0, 0, 112, 108)), (-228, ov(0, 0, 120, 116))]).tube("xy", -305, -220, (0, 0), 41, "", True, cotes=10)
axe("avbras_axe", "Axe du coude", 64)
q = P("main_paume", "Paume", PEAU, "Le poing est fermé pour de bon : il n'a jamais eu besoin d'autre chose.")
q.coque("xy", [(-236, ov(12, 0, 104, 122, e=4)), (-196, ov(8, 0, 128, 148, e=4)), (-96, ov(6, 0, 132, 150, e=4)), (-28, ov(0, 0, 86, 90, e=3))]).cadre("poignet", (0, 0, 0), **AX).cadre("prise", (-20, 0, -150))
q = P("main_doigts", "Doigts", CLAIR)
for i in range(4): q.coque("xz", [(-117 + 78*i - 34, rc(-58, -190, 160, 104, 30)), (-117 + 78*i + 34, rc(-58, -190, 160, 104, 30))])
P("main_pouce", "Pouce", FONCE).coque("xz", [(-128, rc(-10, -118, 90, 116, 24)), (-186, rc(-30, -132, 130, 78, 24)), (-200, rc(-34, -132, 100, 52, 18))])
P("main_poignet", "Rotule du poignet", ACIER).boule((0, 0, 0), 52)

# ---------------------------------------------------------------- jambe (origine : la hanche)
TH, SH, AN = 370, 340, 90
VJ = (118, -112, -118); VJb = (118, -104, -62)
P("cuisse_rotule", "Rotule de la hanche", LAITON).boule((0, 0, 0), 95).cadre("axe", (0, 0, 0), **AX).cadre("ecart", (0, 0, 0), z=(0, 1, 0), x=(0, 0, 1))
q = P("cuisse_os", "Os de la cuisse", ACIER); q.tube("xy", -290, -60, (0, 0), 46, cotes=10); q.boule((0, 0, 0), 97, "La coupelle posée sur la rotule.", True); chape(q, -TH, 52, 42, 66, 74)
q.plaque("yz", 62, 86, [(20, -165), (20, -95), (VJ[1]+12, -88), (VJ[1]-26, -102), (VJ[1]-26, -134), (VJ[1]+12, -148)], "L'attache du vérin."); q.plaque("xy", -160, -100, rc(42, 0, 88, 40))
q.tube("yz", 64, 140, VJ[1:], 12, "Le tourillon du vérin.", cotes=8).cadre("ecart", (0, 0, 0), z=(0, 1, 0), x=(0, 0, 1)).cadre("genou", (0, 0, -TH), **AX).cadre("verin", VJ, **AX)
q = P("cuisseau", "Muscle de la cuisse", CLAIR, "Tout ce qui grossit avec la vitesse.")
q.coque("xy", [(-292, ov(0, -4, 84, 84)), (-225, ov(-4, 0, 118, 126)), (-140, ov(-2, 4, 132, 140)), (-84, ov(0, 6, 92, 100))]).boule((0, 0, 0), 98, "", True).tube("xy", -300, -60, (0, 0), 47, "", True, cotes=10).plaque("xy", -300, -60, rc(108, -60, 60, 250), "", True)
P("verin_jambe", "Corps du vérin de la jambe", ACIER).tube("xy", -272, -22, (0, 0), 27, cotes=8).tube("yz", -17, 17, (0, 0), 13, "", True, cotes=8).tube("xy", -280, -252, (0, 0), 33, cotes=8).tube("yz", -17, 17, (0, 0), 29, cotes=8).tube("yz", -17, 17, (0, 0), 13, "", True, cotes=8).tube("xy", -281, -40, (0, 0), 15.5, "", True, cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("fut", (0, 0, 0))
for nom, titre, coul in (("verin_flanc", "Corps du vérin de flanc", ACIER), ("tige_flanc", "Tige du vérin de flanc", LAITON)):
    q = P(nom, titre, coul).tube("yz", -15, 15, (0, 0), 25, cotes=8).tube("yz", -16, 16, (0, 0), 12, "", True, cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("fut", (0, 0, 0))
    if nom[0] == "v": q.tube("xy", 22, 190, (0, 0), 23, cotes=8).tube("xy", 172, 198, (0, 0), 28, cotes=8).tube("xy", 40, 199, (0, 0), 13.5, "", True, cotes=8)
    else: q.tube("xy", -210, -10, (0, 0), 13, cotes=8)
P("tige_jambe", "Tige du vérin de la jambe", LAITON).tube("xy", 10, 262, (0, 0), 15, cotes=8).tube("yz", -17, 17, (0, 0), 29, cotes=8).tube("yz", -17, 17, (0, 0), 13, "", True, cotes=8).cadre("axe", (0, 0, 0), **AX).cadre("fut", (0, 0, 0))
q = P("tibia_os", "Os du tibia", ACIER); langue(q, 0, 50, 39, -92); q.tube("xy", -270, -80, (0, 0), 42, cotes=10); chape(q, -SH, 44, 40, 60, 62)
q.plaque("yz", 64, 86, [(-20, -128), (-20, -84), (VJb[1]+14, -40), (VJb[1]-24, -44), (VJb[1]-24, -78), (VJb[1]+10, -90)], "Le levier que tire le vérin."); q.plaque("xy", -128, -88, rc(43, 0, 86, 40))
q.tube("yz", 66, 140, VJb[1:], 12, "Le tourillon du vérin.", cotes=8).cadre("genou", (0, 0, 0), **AX).cadre("cheville", (0, 0, -SH), **AX).cadre("verin", VJb, **AX)
q = P("tibia_mollet", "Mollet", PEAU).coque("xy", [(-215, ov(0, 6, 92, 96)), (-150, ov(0, 14, 108, 114)), (-90, ov(0, 6, 88, 90))]).tube("xy", -220, -80, (0, 0), 43, "", True, cotes=10)
q.plaque("xy", -135, -80, rc(75, -60, 40, 180), "", True).plaque("xy", -135, -80, rc(40, 0, 100, 46), "", True).plaque("xy", -106, -80, rc(0, 0, 82, 106), "", True)
P("tibia_botte", "Tige de la botte", CUIR).coque("xy", [(-268, ov(0, 0, 98, 104)), (-205, ov(0, 4, 112, 120)), (-172, ov(0, 6, 128, 138))]).tube("xy", -275, -160, (0, 0), 43, "", True, cotes=10)
axe("tibia_axe", "Axe du genou", 68)
TY = -132
q = P("pied_botte", "Botte", CUIR); langue(q, 0, 42, 37, -50)
q.coque("xz", [(108, rc(0, -46, 150, 62, 18)), (60, rc(0, -44, 196, 68, 18)), (-60, rc(0, -46, 206, 64, 18)), (TY + 6, rc(0, -52, 214, 52, 16))][::-1]).cadre("cheville", (0, 0, 0), **AX).cadre("orteils", (0, TY, -62), **AX)
q.tube("yz", -110, 110, (TY, -62), 24, "", True, cotes=8)
q.plaque("xy", -56, 0, rc(-52, 0, 26, 112), "La place des joues de la chape.", True).plaque("xy", -56, 0, rc(52, 0, 26, 112), "", True)
P("pied_semelle", "Semelle", "#3a2420").plaque("xy", -90, -76, [(-84, 116), (-108, 70), (-114, TY + 26), (114, TY + 26), (108, 70), (84, 116)])
axe("pied_axe", "Axe de la cheville", 62)
q = P("orteils", "Bout de la botte", CUIR, "Il plie quand le pied pousse.").tube("yz", -98, 98, (0, 0), 22, cotes=8).coque("xz", [(-24, rc(0, 10, 214, 54, 16)), (-90, rc(0, 6, 206, 44, 14)), (-142, rc(0, 0, 150, 26, 8))][::-1]).cadre("axe", (0, 0, 0), **AX)
q.plaque("xz", -30, 0, rc(0, 0, 60, 30))
P("orteils_semelle", "Bout de la semelle", "#3a2420").plaque("xy", -28, -14, [(-114, -14), (-110, -92), (-80, -148), (80, -148), (110, -92), (114, -14)])

# ---------------------------------------------------------------- assemblage
A = ['partdown 3', 'assembly "Ibrek Iou, automate articulé" {']
J = []
def use(nom, f=None, miroir=False): A.append('  use %s = part("%s.part"%s)' % (nom, f or nom, ", mirror: yz" if miroir else ""))
def fixe(base, nom): J.append("  joint pose_%s = fixed(%s.repere, %s.repere, same_way: true)" % (nom, base, nom))
def pivot(j, a, b, lim, opt=""): J.append("  joint %s = revolute(%s, %s, limit: %d..%d deg, at: 0 deg, same_way: true%s)" % (j, a, b, lim[0], lim[1], opt))
for x in ("bassin_sacrum", "bassin_slip", "bassin_axe", "bassin_ceinture", "bassin_boucle", "ventre_rotule", "ventre_soufflet", "ventre_coque", "torse_rotule", "torse_attaches", "torse_coque", "torse_pecs", "torse_coeur", "torse_col", "torse_cardans", "torse_palier", "torse_noeud", "cle", "cape2", "cape3", "cape4", "cape4_bande",
          "tete_rotule", "tete_crane", "tete_details", "tete_yeux", "tete_axes", "tete_cheveux", "sourcil", "pupilles", "machoire", "machoire_dents", "machoire_fond"): use(x)
A.append("  frame sol = place(origin: [0, 0, 800 mm], z: [0, 0, 1], x: [1, 0, 0])")
J.append("  joint debout = fixed(sol, bassin_sacrum.repere, same_way: true)")
for x in ("slip", "axe", "ceinture", "boucle"): fixe("bassin_sacrum", "bassin_" + x)
J.append("  joint bas_du_dos = ball(bassin_sacrum.dos, ventre_rotule.repere, limit: 6 deg, same_way: true)")
fixe("ventre_rotule", "ventre_soufflet"); fixe("ventre_rotule", "ventre_coque")
J.append("  joint taille = ball(ventre_rotule.taille, torse_rotule.repere, limit: 7 deg, same_way: true)")
for x in ("coque", "attaches", "pecs", "coeur", "col", "cardans", "palier", "noeud"): fixe("torse_rotule", "torse_" + x)
J.append("  joint remontoir = revolute(torse_coque.cle, cle.axe, limit: -360..360 deg, same_way: true)")
pivot("cape_haut", "torse_coque.cape", "cape2.axe", (0, 60)); pivot("cape_milieu", "cape2.suite", "cape3.axe", (-10, 50)); pivot("cape_bas", "cape3.suite", "cape4.axe", (-10, 50)); fixe("cape4", "cape4_bande")
J.append("  joint cou = ball(torse_coque.cou, tete_rotule.repere, limit: 7 deg, same_way: true)")
for x in ("crane", "details", "yeux", "axes", "cheveux"): fixe("tete_rotule", "tete_" + x)
pivot("bouche", "tete_crane.machoire", "machoire.axe", (0, 9)); fixe("machoire", "machoire_dents"); fixe("machoire", "machoire_fond")
J.append("  joint humeur = prismatic(tete_crane.sourcil, sourcil.repere, limit: -18..20 mm, at: 0 mm, same_way: true)")
J.append("  joint regard = fixed(tete_crane.regard, pupilles.repere, same_way: true)")
for c, mi in (("g", False), ("d", True)):
    s = -1 if mi else 1
    def lim(a, b): return (a, b) if s > 0 else (-b, -a)
    for x in ("bras_rotule", "bras_os", "bras_epaule", "biceps", "verin_bras", "tige_bras", "avbras_os", "avbras_coque", "avbras_manchette", "avbras_axe", "main_paume", "main_doigts", "main_pouce", "main_poignet",
              "hanche_coque", "hanche_fesse", "hanche_bras", "hanche_attache", "verin_flanc", "tige_flanc", "cuisse_rotule", "cuisse_os", "cuisseau", "verin_jambe", "tige_jambe", "tibia_os", "tibia_mollet", "tibia_botte", "tibia_axe", "pied_botte", "pied_semelle", "pied_axe", "orteils", "orteils_semelle"): use(x + "_" + c, x, mi)
    f = lambda a, b: J.append("  joint pose_%s_%s = fixed(%s_%s.repere, %s_%s.repere, same_way: true)" % (b, c, a, c, b, c))
    k = lambda x: x + "_" + c
    pivot(k("epaule"), "torse_coque." + k("epaule"), k("bras_rotule") + ".axe", lim(-180, 60))
    pivot(k("ecart"), k("bras_rotule") + ".ecart", k("bras_os") + ".ecart", lim(-20, 0))
    f("bras_os", "bras_epaule"); f("bras_os", "biceps")
    pivot(k("coude"), k("bras_os") + ".coude", k("avbras_os") + ".coude", lim(-90, 0))
    for x in ("avbras_coque", "avbras_manchette", "avbras_axe"): f("avbras_os", x)
    pivot(k("poignet"), k("avbras_os") + ".poignet", k("main_poignet") + ".repere".replace("repere", "axe"), lim(-15, 15))
    for x in ("main_paume", "main_doigts", "main_pouce"): f("main_poignet", x)
    pivot(k("aile"), "bassin_sacrum." + k("aile"), k("hanche_coque") + ".axe", (-12, 12))
    for x in ("fesse", "bras", "attache"): f("hanche_coque", "hanche_" + x)
    dy, dz = FH[0] - FB[0], LZ + VZ + FH[1] - FB[1]
    J.append("  joint flanc_bas_%s = revolute(%s.verin, %s.axe, limit: -12..12 deg, at: %.2f deg, same_way: true)" % (c, k("hanche_coque"), k("verin_flanc"), math.degrees(math.atan2(dy, dz)) * s))
    J.append("  joint coulisse_flanc_%s = prismatic(%s.fut, %s.fut, limit: 285..380 mm, at: %.2f mm, same_way: true)" % (c, k("verin_flanc"), k("tige_flanc"), math.hypot(dy, dz)))
    pivot(k("hanche"), k("hanche_coque") + ".hanche", k("cuisse_rotule") + ".axe", lim(-38, 18))
    pivot(k("ecart_jambe"), k("cuisse_rotule") + ".ecart", k("cuisse_os") + ".ecart", lim(-12, 0))
    f("cuisse_os", "cuisseau")
    pivot(k("genou"), k("cuisse_os") + ".genou", k("tibia_os") + ".genou", lim(0, 85))
    for x in ("tibia_mollet", "tibia_botte", "tibia_axe"): f("tibia_os", x)
    pivot(k("cheville"), k("tibia_os") + ".cheville", k("pied_botte") + ".cheville", lim(-20, 25)); f("pied_botte", "pied_semelle"); f("pied_botte", "pied_axe")
    pivot(k("orteil"), k("pied_botte") + ".orteils", k("orteils") + ".axe", lim(-40, 5)); f("orteils", "orteils_semelle")
    for m, os1, os2, art, A0, B0, L in (("bras", "bras_os", "avbras_os", "coude", VB, VBb, UA), ("jambe", "cuisse_os", "tibia_os", "genou", VJ, VJb, TH)):
        by, bz = B0[1], B0[2] - L
        d = math.hypot(by - A0[1], bz - A0[2]); ang = math.degrees(math.atan2(by - A0[1], -(bz - A0[2]))) * s
        J.append("  joint verin_haut_%s_%s = revolute(%s.verin, %s.axe, free: true, at: %.2f deg, same_way: true)" % (m, c, k(os1), k("verin_" + m), ang))
        J.append("  joint coulisse_%s_%s = prismatic(%s.fut, %s.fut, free: true, at: %.2f mm, same_way: true)" % (m, c, k("verin_" + m), k("tige_" + m), -d))
        J.append("  close verin_bas_%s_%s = revolute(%s.axe, %s.verin, same_way: true)" % (m, c, k("tige_" + m), k(os2)))
PIECES["main_poignet"].cadre("axe", (0, 0, 0), **AX)
for x in PIECES.values(): open(os.path.join(D, x.nom + ".part.txt"), "w").write(x.texte())
open(os.path.join(D, "main.asm.txt"), "w").write("\n".join(A + J) + "\n}\n")
json.dump({"v": 1, "createdOnFiles": {"v": 1, "at": "2026-12-27T16:00:00Z"}, "title": "Ibrek Iou, automate articulé", "units": "metric", "couldInjure": True, "risks": [],
  "suggest": [{"title": "Try it", "about": "Le faire marcher et cogner"}, {"title": "Show travel", "about": "La course de chaque articulation"}]}, open(os.path.join(D, "design.json"), "w"), ensure_ascii=False)
print(len(PIECES), "pièces")
