"""Convertit la planche dessinée dans 3D Builds (export « built » en JSON) en modeles/planche.glb.

    python3 outils/modele_planche.py planche.json modeles/planche.glb

Les faces cachées entre deux pièces sont retirées, les millimètres deviennent des mètres,
et Z en haut devient Y en haut, le nez vers -Z comme partout dans le jeu.
"""
import base64, json, struct, sys
import numpy as np

# Les nœuds que planche.gd manipule à part ; tout le reste forme le corps.
GROUPES = {"capot": "reacteur", "bague": "reacteur", "ogive": "reacteur", "sangle": "reacteur",
           "tuyere": "reacteur", "flamme": "flamme", "halo": "halo", "coussin": "corps"}
PIVOT = (0.25, -0.044, 0.58)  # Le bras du réacteur : il grossit depuis là.


def tableau(s, t, n):
    return np.frombuffer(base64.b64decode(s), dtype=t).reshape(-1, n)


def dedans(p, tri):
    """Le point est-il dans ce solide fermé ? (angle solide total)"""
    a, b, c = (tri[:, k] - p for k in range(3))
    la, lb, lc = (np.linalg.norm(x, axis=1) for x in (a, b, c))
    haut = np.einsum("ij,ij->i", a, np.cross(b, c))
    bas = la * lb * lc + (a * b).sum(1) * lc + (b * c).sum(1) * la + (c * a).sum(1) * lb
    return abs(np.arctan2(haut, bas).sum() * 2) > 2 * np.pi


def lit(chemin):
    d = json.load(open(chemin))
    corps = []
    for b in d["bodies"]:
        f = d["shapes"][b["shape"]]
        m = np.array(b["matrix"], float).reshape(4, 4).T
        p = tableau(f["positions"], "<f4", 3) @ m[:3, :3].T + m[:3, 3]
        n = tableau(f["normals"], "<f4", 3) @ m[:3, :3].T
        i = tableau(f["indices"], "<u4", 3)
        t, nt = p[i], n[i].mean(1)
        envers = (np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0]) * nt).sum(1) < 0
        t[envers] = t[envers][:, ::-1]
        corps.append((b["id"].split("#")[1], b["color"], t))
    return corps


PLAT = np.cos(np.radians(1.2))


def normales(p, f):
    n = np.cross(p[f[:, 1]] - p[f[:, 0]], p[f[:, 2]] - p[f[:, 0]])
    return n, np.linalg.norm(n, axis=1)


def refond(tri):
    """Retire chaque point posé au milieu d'un pan ou d'une arête droite, sans changer la forme."""
    p, f = np.unique((tri.reshape(-1, 3) / 0.02).round(), axis=0, return_inverse=True)
    p, f = p * 0.02, f.reshape(-1, 3)
    f = f[(f[:, 0] != f[:, 1]) & (f[:, 1] != f[:, 2]) & (f[:, 2] != f[:, 0])]
    encore = True
    while encore:
        encore = False
        for v in range(len(p)):
            ici = (f == v).any(1)
            if not ici.any():
                continue
            g = f[ici]
            n, a = normales(p, g)
            grandes = a > 1e-3
            u = n[grandes] / a[grandes, None]
            for w in np.unique(g[g != v]):
                apres = np.where(g == v, w, g)
                apres = apres[(apres == w).sum(1) == 1]
                n2, a2 = normales(p, apres)
                if len(apres) == 0 or (a2 < 1).any():
                    continue
                u2 = n2 / a2[:, None]
                # Mêmes orientations, même surface de chaque pan : la forme n'a pas bougé.
                proche = u2 @ u.T
                if (proche.max(1) < PLAT).any() or (proche.max(0) < PLAT).any():
                    continue
                if abs(a2.sum() - a.sum()) > 2e-3 * a.sum() or np.linalg.norm(n2.sum(0) - n.sum(0)) > 2e-3 * a.sum():
                    continue
                f = np.concatenate([f[~ici], apres])
                encore = True
                break
    t = p[f]
    ecart = abs(volume(t) / volume(tri) - 1)
    assert ecart < 0.01, f"la forme a changé ({ecart:.1%})"
    return t


def volume(t):
    return np.einsum("ij,ij->i", t[:, 0], np.cross(t[:, 1], t[:, 2])).sum() / 6


# Où regarder dans un triangle : trop peu de points, et un grand pan caché par ses seuls coins disparaît.
POINTS = [(0.02 + 0.94 * i / 8, 0.02 + 0.94 * j / 8, 0.02 + 0.94 * (8 - i - j) / 8) for i in range(9) for j in range(9 - i)]


def visibles(corps):
    for k, (nom, coul, tri) in enumerate(corps):
        autres = [c[2] for j, c in enumerate(corps) if j != k]
        garde = []
        for t in tri:
            n = np.cross(t[1] - t[0], t[2] - t[0])
            if np.linalg.norm(n) < 1e-3:
                continue
            n /= np.linalg.norm(n)
            pts = [np.array(p) @ t for p in POINTS]
            garde.append(not all(any(dedans(p + n * 0.5, a) for a in autres) for p in pts))
        yield nom, coul, tri[[i for i, g in zip([i for i, t in enumerate(tri)
              if np.linalg.norm(np.cross(t[1] - t[0], t[2] - t[0])) >= 1e-3], garde) if g]]


def lineaire(h):
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c] + [1]


def ecrit(noeuds, sortie, places={}):
    """Un nœud par groupe, une surface par matière : une couleur « #rrggbb », ou un nom (blanc)."""
    bloc, vues, acces, mats, mailles, liste = b"", [], [], [], [], []
    for g, couleurs in noeuds.items():
        prims = []
        for coul, ts in couleurs.items():
            if isinstance(ts[0], tuple):  # Avec ses normales : une surface lissée.
                t, n = (np.concatenate(x) for x in zip(*ts))
            else:
                t = np.concatenate(ts)
                n = np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0])
                n = np.repeat(n / np.linalg.norm(n, axis=1, keepdims=True), 3, 0)
            for a in (t.reshape(-1, 3), n):
                a = a.astype("<f4")
                acces.append({"bufferView": len(vues), "componentType": 5126, "count": len(a), "type": "VEC3",
                              "min": a.min(0).tolist(), "max": a.max(0).tolist()})
                vues.append({"buffer": 0, "byteOffset": len(bloc), "byteLength": a.nbytes})
                bloc += a.tobytes()
            if coul not in mats:
                mats.append(coul)
            prims.append({"attributes": {"POSITION": len(acces) - 2, "NORMAL": len(acces) - 1},
                          "material": mats.index(coul)})
        nd = {"name": g, "mesh": len(mailles)}
        if g in places:
            nd["translation"] = places[g]
        mailles.append({"name": g, "primitives": prims})
        liste.append(nd)
    doc = {"asset": {"version": "2.0"}, "scene": 0, "scenes": [{"nodes": list(range(len(liste)))}],
           "nodes": liste, "meshes": mailles, "accessors": acces, "bufferViews": vues,
           "buffers": [{"byteLength": len(bloc)}],
           "materials": [{"name": c.lstrip("#"), "pbrMetallicRoughness": {"baseColorFactor": lineaire(c if c[0] == "#" else "#ffffff"), "metallicFactor": 0}}
                         for c in mats]}
    j = json.dumps(doc, separators=(",", ":")).encode()
    j += b" " * (-len(j) % 4)
    with open(sortie, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, 28 + len(j) + len(bloc)))
        f.write(struct.pack("<I4s", len(j), b"JSON") + j + struct.pack("<I4s", len(bloc), b"BIN\0") + bloc)
    compte = {g: sum(len(t[0] if isinstance(t, tuple) else t) for l in c.values() for t in l) for g, c in noeuds.items()}
    print(compte, "total", sum(compte.values()))


def main(entree, sortie):
    noeuds = {}
    for nom, coul, tri in visibles(lit(entree)):
        base, _, cote = nom.partition("_")
        g = GROUPES.get(base, "corps")
        if g in ("reacteur", "flamme"):
            g += "_" + cote
        t = np.stack([tri[..., 0], tri[..., 2], -tri[..., 1]], -1) / 1000
        if g[:4] in ("reac", "flam"):
            t = t - np.array(PIVOT) * [1 if cote == "d" else -1, 1, 1]
        noeuds.setdefault(g, {}).setdefault(coul, []).append(t)
    ecrit(noeuds, sortie, {g: [PIVOT[0] * (1 if g.endswith("_d") else -1), PIVOT[1], PIVOT[2]]
                           for g in noeuds if g[:4] in ("reac", "flam")})


if __name__ == "__main__":
    main(*sys.argv[1:3])
