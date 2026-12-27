"""Convertit le Tamanorme (3D Builds, export « built » en JSON) en modeles/tamanorme.glb.

    python3 outils/dessin_tamanorme.py DOSSIER       # écrit les fichiers à ouvrir dans 3D Builds
    python3 outils/modele_tamanorme.py tamanorme.json modeles/tamanorme.glb

Un nœud par pièce mobile, dessiné autour de sa propre articulation : c'est machine.gd qui les place.
Les faces cachées à l'intérieur d'une même pièce sont retirées ; celles que découvre l'arrachage restent.
"""
import json, sys
import numpy as np
from modele_planche import ecrit, refond, tableau, visibles


def main(entree, sortie):
    d = json.load(open(entree))
    groupes = {}
    for b in d["bodies"]:
        nom = b["id"].split("#")[1]
        if nom.startswith("autre_"):  # La seconde roue : la même.
            continue
        f = d["shapes"][b["shape"]]
        i = tableau(f["indices"], "<u4", 3)
        t = tableau(f["positions"], "<f4", 3)[i].astype(float)
        nt = tableau(f["normals"], "<f4", 3)[i].mean(1)
        envers = (np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0]) * nt).sum(1) < 0
        t[envers] = t[envers][:, ::-1]
        groupes.setdefault(nom.split("_")[0], []).append((nom, b["color"], refond(t)))
    noeuds = {}
    for os_, corps in groupes.items():
        for _, coul, tri in visibles(corps):
            if len(tri):
                noeuds.setdefault(os_, {}).setdefault(coul, []).append(np.stack([tri[..., 0], tri[..., 2], -tri[..., 1]], -1) / 1000)
    ecrit(noeuds, sortie)


if __name__ == "__main__":
    main(*sys.argv[1:3])
