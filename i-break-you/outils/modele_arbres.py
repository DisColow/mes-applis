"""Convertit le sapin et l'arbre (3D Builds, export « built » en JSON) en modeles/arbres.glb.

    python3 outils/dessin_arbres.py DOSSIER          # écrit les fichiers à ouvrir dans 3D Builds
    python3 outils/modele_arbres.py arbres.json modeles/arbres.glb

Sert aussi pour dessin_engins.py, vers modeles/engins.glb.

Comme modele_objets.py, mais il refond d'abord les pans plats : 3D Builds les découpe en dizaines de
triangles, et il y a 400 arbres dans la forêt.
"""
import json, sys
import numpy as np
from modele_planche import ecrit, lit, refond, visibles

def main(entree, sortie):
    places = {b["id"].split("#")[1]: np.array(b["matrix"], float).reshape(4, 4).T[:3, 3] for b in json.load(open(entree))["bodies"]}
    pieces, noeuds = {}, {}
    for nom, coul, tri in lit(entree):
        pieces.setdefault("_".join(nom.split("_")[:2]), []).append((nom, coul, refond(tri - places[nom])))
    for piece, corps in pieces.items():
        for _, coul, tri in visibles(corps):
            noeuds.setdefault(piece, {}).setdefault(coul, []).append(np.stack([tri[..., 0], tri[..., 2], -tri[..., 1]], -1) / 1000)
    ecrit(noeuds, sortie)


if __name__ == "__main__":
    main(*sys.argv[1:3])
