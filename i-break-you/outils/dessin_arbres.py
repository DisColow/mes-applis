"""Dessine le sapin et l'arbre d'automne, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_arbres.py DOSSIER

Z en haut, en millimètres, le pied à l'origine. Chaque corps s'appelle ARBRE_piece_partie : modele_arbres.py
fait un nœud par pièce. La forêt n'affiche que le tronc, le houppier et la cime : c'est là qu'il faut
économiser les triangles, il y a 400 arbres. Le reste ne se voit que sur un arbre isolé ou arraché.
"""
import math, os, sys
D = sys.argv[1] + "/project/"
BOIS, RACINE, CREUX = "#9e573d", "#8a4a36", "#4a2a2c"
PIECES = []


def n(v):
    v = round(v, 5)  # Au dixième près, les pans se vrillent et leurs triangles se multiplient.
    return "0" if v == 0 else f"{v:.9g} mm"


class P:
    """Une pièce d'une seule couleur, faite de volumes tendus d'un contour au suivant."""
    def __init__(s, nom, titre, coul, feuille=False):
        s.nom, s.titre, s.coul, s.feuille, s.l, s.k = nom, titre, coul, feuille, [], 0
        PIECES.append(s)

    def monte(s, etapes, quoi):
        """[(hauteur, contour), ...] : d'une étape à l'autre, les côtés restent parallèles, donc plats."""
        s.k += 1
        s.l.append(f"  // {quoi}")
        for i, (z, pts) in enumerate(etapes):
            s.l.append(f"  sketch f{s.k}_{i} on xy({n(z)}) {{ s = polygon([" + ", ".join(f"[{n(a)}, {n(b)}]" for a, b in pts) + "]) }")
        for i in range(len(etapes) - 1):
            s.l.append(f"  f{s.k}_pan{i} = loft([f{s.k}_{i}, f{s.k}_{i + 1}])")
        return s

    def texte(s):
        mat = ('"Foliage" (density: 60 kg/m3)', "mold") if s.feuille else ('"Pine" (density: 500 kg/m3)', "saw")
        return (f'partdown 3\npart "{s.titre}" {{\n  material {mat[0]}\n  color "{s.coul}"\n  made by {mat[1]}\n\n' + "\n".join(s.l) +
                "\n  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n}\n")


def rond(r, k, cx=0, cy=0, a0=0.0):
    return [(cx + r * math.cos(a0 + i * 2 * math.pi / k), cy + r * math.sin(a0 + i * 2 * math.pi / k)) for i in range(k)]


def etoile(r, k, cx=0, cy=0, a0=0.0, creux=0.7):
    """Un étage de sapin vu de dessus : des branches en pointe. Même creux partout, sinon les pans se vrillent."""
    return [(cx + q * math.cos(a0 + i * math.pi / k), cy + q * math.sin(a0 + i * math.pi / k))
            for i in range(2 * k) for q in [r if i % 2 == 0 else r * creux]]


def boule(p, x, y, z, r, h, k=6, a0=0.0, quoi="Une touffe de feuilles."):
    """Une touffe à facettes : ventrue en bas, plus pointue en haut."""
    p.monte([(z - h * 0.5, rond(r * 0.55, k, x, y, a0)), (z - h * 0.16, rond(r, k, x, y, a0)),
             (z + h * 0.2, rond(r * 0.9, k, x, y, a0)), (z + h * 0.5, rond(r * 0.42, k, x, y, a0))], quoi)


def racines(m, r, angles):
    q = P(m + "_racines_bras", "Racines", RACINE)
    q.monte([(-420, rond(r * 0.8, 6)), (30, rond(r, 6))], "La motte, sous terre.")
    for i, a in enumerate(angles):
        c, s = math.cos(a), math.sin(a)
        l = 520 + 90 * (i % 3)
        q.monte([(-560 - 70 * (i % 2), rond(35, 4, c * l, s * l, a)), (-90, rond(120, 4, c * r * 0.7, s * r * 0.7, a))], "Une racine : on ne la voit qu'une fois l'arbre arraché.")


def sapin():
    P("sapin_tronc_bois", "Tronc", BOIS).monte([(-120, rond(330, 6)), (330, rond(200, 6)), (1500, rond(150, 6))], "Le tronc, évasé au pied.")
    racines("sapin", 300, [0.3, 1.6, 2.9, 4.1, 5.3])
    for i, (piece, z0, z1, r0, r1, x, y, a, coul) in enumerate((
            ("houppier", 930, 2200, 1370, 400, 0, 0, 0.0, "#157c6a"),
            ("houppier", 1720, 2880, 1130, 310, 45, -30, 0.55, "#1a8f78"),
            ("houppier", 2430, 3500, 870, 210, -30, 35, 0.2, "#27a087"),
            ("cime", 3080, 4300, 590, 25, 25, 10, 0.75, "#43b797"))):
        P(f"sapin_{piece}_etage{i + 1}", "Cime" if piece == "cime" else "Étage de branches", coul, True).monte(
            [(z0, etoile(r0, 6, x, y, a)), (z1, etoile(r1, 6, x * 1.6, y * 1.6, a))], "Des branches en jupe, un peu de travers.")
    q = P("sapin_pommes_ecailles", "Pommes de pin", "#c98246")
    for a, r, z in ((0.0, 1180, 930), (2.09, 1190, 930), (4.19, 1170, 930), (1.6, 950, 1720), (3.69, 960, 1720)):
        x, y = r * math.cos(a), r * math.sin(a)
        q.monte([(z - 330, rond(40, 5, x, y)), (z - 210, rond(105, 5, x, y)), (z + 40, rond(55, 5, x, y))], "Une pomme de pin, pendue sous une branche.")


def arbre():
    t = P("arbre_tronc_bois", "Tronc", BOIS)
    t.monte([(-120, rond(360, 6)), (380, rond(215, 6)), (1750, rond(165, 6))], "Le tronc, évasé au pied.")
    for a, r, z0, z1 in ((0.3, 620, 1250, 2050), (2.5, 560, 1400, 2150)):
        t.monte([(z0, rond(95, 4, 60 * math.cos(a), 60 * math.sin(a), a)), (z1, rond(60, 4, r * math.cos(a), r * math.sin(a), a))], "Une grosse branche.")
    racines("arbre", 320, [0.0, 1.2, 2.6, 3.8, 5.0])
    boule(P("arbre_houppier_gros", "Feuillage", "#ffa833", True), -60, 0, 2640, 1240, 1900, 7, 0.2, "Le gros du feuillage.")
    b = P("arbre_houppier_bas", "Feuillage du bas", "#f08c28", True)
    boule(b, 820, 240, 2250, 660, 1080, 6, 0.5)
    boule(b, -760, -420, 2180, 600, 980, 6, 0.1)
    boule(P("arbre_cime_touffe", "Touffe du haut", "#ffc74d", True), 300, -160, 3560, 780, 1150, 6, 0.8, "La touffe du haut, la première à partir.")
    q = P("arbre_nid_brindilles", "Nid", "#b9854a")
    q.monte([(2700, rond(200, 7, 980, -720)), (2910, rond(330, 7, 980, -720))], "Un nid, posé au bord du feuillage.")
    P("arbre_nid_creux", "Fond du nid", CREUX).monte([(2895, rond(235, 7, 980, -720)), (2920, rond(250, 7, 980, -720))], "Le creux du nid.")
    o = P("arbre_nid_oeufs", "Œufs", "#dff3ff")
    for x, y in ((890, -780), (1070, -770), (975, -610)):
        o.monte([(2880, rond(65, 6, x, y)), (2970, rond(85, 6, x, y)), (3075, rond(35, 6, x, y))], "Un œuf.")
    c = P("arbre_champignons_pied", "Pieds des champignons", "#fff2cc")
    h = P("arbre_champignons_chapeau", "Chapeaux", "#e8433f")
    for x, y, e in ((330, 330, 1.0), (520, 190, 0.7)):
        c.monte([(-40, rond(60 * e, 6, x, y)), (230 * e, rond(45 * e, 6, x, y))], "Un pied.")
        h.monte([(200 * e, rond(170 * e, 7, x, y)), (290 * e, rond(140 * e, 7, x, y)), (380 * e, rond(45 * e, 7, x, y))], "Un chapeau rouge.")


os.makedirs(D, exist_ok=True)
for f in os.listdir(D):
    if f.endswith(".part.txt"):
        os.remove(D + f)
sapin()
arbre()
for p in PIECES:
    open(D + p.nom + ".part.txt", "w").write(p.texte())
with open(D + "main.asm.txt", "w") as f:
    f.write('partdown 3\nassembly "Sapin et arbre d\'automne" {\n')
    for p in PIECES:
        f.write(f'  use {p.nom} = part("{p.nom}.part")\n')
    for m, x in (("sapin", -1900), ("arbre", 1900)):
        f.write(f"  frame ici_{m} = place(origin: [{n(x)}, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n")
        for p in PIECES:
            if p.nom.startswith(m + "_"):
                f.write(f"  joint pose_{p.nom} = fixed(ici_{m}, {p.nom}.repere, same_way: true)\n")
    f.write("}\n")
print(len(PIECES), "pièces")
