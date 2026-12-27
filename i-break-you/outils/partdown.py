"""De quoi écrire des pièces et un assemblage pour 3D Builds. Voir dessin_engins.py pour un exemple.

Z en haut, l'avant vers +Y, en millimètres.
"""
import math, os


def n(v):
    v = round(v, 5)  # Au dixième près, les pans se vrillent et leurs triangles se multiplient.
    return "0" if v == 0 else f"{v:.9g} mm"


def poly(pts):
    return "polygon([" + ", ".join(f"[{n(a)}, {n(b)}]" for a, b in pts) + "])"


def rond(r, k, cx=0.0, cy=0.0, a0=None):
    a0 = math.pi / k if a0 is None else a0
    return [(cx + r * math.cos(a0 + i * 2 * math.pi / k), cy + r * math.sin(a0 + i * 2 * math.pi / k)) for i in range(k)]


def coins(x0, y0, x1, y1, c):
    """Rectangle à coins coupés à 45° : d'une étape à l'autre, les tôles restent planes."""
    return [(x1, y0 + c), (x1, y1 - c), (x1 - c, y1), (x0 + c, y1), (x0, y1 - c), (x0, y0 + c), (x0 + c, y0), (x1 - c, y0)]


class Piece:
    """Une pièce d'une seule couleur, faite de formes à facettes. Nom : OBJET_piece_partie."""
    def __init__(s, nom, titre, coul, matiere='"1018 steel"', fait="stamp then weld then coat"):
        s.nom, s.titre, s.coul, s.matiere, s.fait, s.l, s.k = nom, titre, coul, matiere, fait, [], 0

    def _id(s, quoi):
        s.k += 1
        s.l.append(f"  // {quoi}")
        return f"f{s.k}"

    def _pousse(s, plan, pts, de, long, quoi):
        i = s._id(quoi)
        s.l += [f"  sketch {i}_plan on {plan}({n(de)}) {{ p0 = {poly(pts)} }}", f"  {i} = extrude({i}_plan, {n(long)})"]
        return s

    def cote(s, pts, x0, x1, quoi):
        """Un profil vu de côté, en (y, z), entre deux x."""
        x0, x1 = sorted((x0, x1))
        return s._pousse("yz", pts, x0, x1 - x0, quoi)

    def face(s, pts, y0, y1, quoi):
        """Un profil vu de face, en (x, z), entre deux y."""
        y0, y1 = sorted((y0, y1))
        return s._pousse("xz", pts, -y1, y1 - y0, quoi)

    def plat(s, pts, z0, z1, quoi):
        """Un profil vu de dessus, en (x, y), entre deux z."""
        return s._pousse("xy", pts, z0, z1 - z0, quoi)

    def boite(s, x0, y0, z0, x1, y1, z1, quoi):
        x0, x1 = sorted((x0, x1)); y0, y1 = sorted((y0, y1))
        return s.plat([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], z0, z1, quoi)

    def tendue(s, axe, etapes, quoi):
        """Une forme tendue d'un contour au suivant : [(position sur l'axe, contour), ...]."""
        i = s._id(quoi)
        plan, sens = {"x": ("yz", 1), "y": ("xz", -1), "z": ("xy", 1)}[axe]
        for k, (pos, pts) in enumerate(etapes):
            s.l.append(f"  sketch {i}_{k} on {plan}({n(sens * pos)}) {{ s = {poly(pts)} }}")
        for k in range(len(etapes) - 1):
            s.l.append(f"  {i}_pan{k} = loft([{i}_{k}, {i}_{k + 1}])")
        return s

    def texte(s):
        return (f'partdown 3\npart "{s.titre}" {{\n  material {s.matiere}\n  color "{s.coul}"\n  made by {s.fait}\n\n' + "\n".join(s.l) +
                "\n  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n}\n")


def ecrit(dossier, titre, pieces, places):
    """Un fichier par pièce, et l'assemblage. places : OBJET ou OBJET_piece -> (x, y, z) où poser."""
    d = dossier + "/project/"
    os.makedirs(d, exist_ok=True)
    for f in os.listdir(d):
        if f.endswith(".part.txt"):
            os.remove(d + f)
    a = f'partdown 3\nassembly "{titre}" {{\n'
    for p in pieces:
        with open(d + p.nom + ".part.txt", "w") as f:
            f.write(p.texte())
        a += f'  use {p.nom} = part("{p.nom}.part")\n'
    for o, (x, y, z) in places.items():
        a += f"  frame ici_{o} = place(origin: [{n(x)}, {n(y)}, {n(z)}], z: [0, 0, 1], x: [1, 0, 0])\n"
    for p in pieces:
        o, piece = p.nom.split("_")[:2]
        ici = f"{o}_{piece}" if f"{o}_{piece}" in places else o
        a += f"  joint pose_{p.nom} = fixed(ici_{ici}, {p.nom}.repere, same_way: true)\n"
    with open(d + "main.asm.txt", "w") as f:
        f.write(a + "}\n")
    print(len(pieces), "pièces")
