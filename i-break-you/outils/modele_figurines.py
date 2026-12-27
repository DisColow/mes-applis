"""Convertit les figurines dessinées dans 3D Builds (export « built » en JSON) en modeles/figurines.glb.

    python3 outils/modele_figurines.py figurines.json modeles/figurines.glb

Un corps s'appelle figure_piece, avec _t ou _s à la fin si le jeu choisit sa teinte (claire ou sombre).
Chaque figure devient un nœud ; ce qui se retire (le formulaire de l'employé) a le sien.
Un millimètre de figurine fait deux centimètres dans le jeu, et le visage regarde vers -Z.
"""
import json, struct, sys
import numpy as np
from modele_planche import lineaire, lit, visibles

ECHELLE = 0.02
DECALAGE = {"norma": 0, "mamie": 70, "recrue": -70}  # Leur place sur l'établi, en mm.


def main(entree, sortie):
    noeuds = {}
    corps = lit(entree)
    for f, dx in DECALAGE.items():
        for nom, coul, tri in visibles([c for c in corps if c[0].startswith(f + "_")]):
            piece = nom.split("_", 1)[1]
            # Le dessous du socle ne se voit que lorsqu'elles volent ; la recrue, trop nombreuse, s'en passe.
            if f == "recrue":
                tri = tri[tri[..., 2].max(1) > 0.01]
            teinte = nom[-1] if nom[-2:] in ("_t", "_s") else "f"
            g = f + "_formulaire" if piece.startswith("formulaire") else f
            if f == "recrue" and piece in ("lunettes", "moustache", "cravate"):
                g = "recrue_visage"
            t = np.stack([dx - tri[..., 0], tri[..., 2], tri[..., 1]], -1) * ECHELLE
            noeuds.setdefault(g, {}).setdefault((teinte, coul), []).append(t)
    bloc, vues, acces, mats, mailles = b"", [], [], [], []
    for g, couleurs in noeuds.items():
        prims = []
        for cle, ts in couleurs.items():
            t = np.concatenate(ts)
            n = np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0])
            n = np.repeat(n / np.linalg.norm(n, axis=1, keepdims=True), 3, 0)
            for a in (t.reshape(-1, 3), n):
                a = a.astype("<f4")
                acces.append({"bufferView": len(vues), "componentType": 5126, "count": len(a), "type": "VEC3",
                              "min": a.min(0).tolist(), "max": a.max(0).tolist()})
                vues.append({"buffer": 0, "byteOffset": len(bloc), "byteLength": a.nbytes})
                bloc += a.tobytes()
            if cle not in mats:
                mats.append(cle)
            prims.append({"attributes": {"POSITION": len(acces) - 2, "NORMAL": len(acces) - 1},
                          "material": mats.index(cle)})
        mailles.append({"name": g, "primitives": prims})
    doc = {"asset": {"version": "2.0"}, "scene": 0, "scenes": [{"nodes": list(range(len(mailles)))}],
           "nodes": [{"name": m["name"], "mesh": k} for k, m in enumerate(mailles)],
           "meshes": mailles, "accessors": acces, "bufferViews": vues, "buffers": [{"byteLength": len(bloc)}],
           "materials": [{"name": t + "_" + c[1:], "pbrMetallicRoughness": {"baseColorFactor": lineaire(c), "metallicFactor": 0}}
                         for t, c in mats]}
    j = json.dumps(doc, separators=(",", ":")).encode()
    j += b" " * (-len(j) % 4)
    with open(sortie, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, 28 + len(j) + len(bloc)))
        f.write(struct.pack("<I4s", len(j), b"JSON") + j + struct.pack("<I4s", len(bloc), b"BIN\0") + bloc)
    print({g: sum(len(t) for l in c.values() for t in l) for g, c in noeuds.items()})


main(*sys.argv[1:3])
