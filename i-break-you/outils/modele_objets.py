"""Convertit les voitures, caisses et objets de rue (3D Builds, export « built » en JSON) en modeles/objets.glb.

    python3 outils/dessin_objets.py DOSSIER          # écrit les fichiers à ouvrir dans 3D Builds
    python3 outils/modele_objets.py objets.json modeles/objets.glb

Chaque corps s'appelle OBJET_piece_partie : un nœud par pièce qui peut s'arracher, autour de l'origine de l'objet.
Une partie en « _t » prend la teinte choisie par le jeu.
"""
import json, sys
import numpy as np
from modele_planche import ecrit, lit, visibles


def main(entree, sortie):
    places = {b["id"].split("#")[1]: np.array(b["matrix"], float).reshape(4, 4).T[:3, 3] for b in json.load(open(entree))["bodies"]}
    pieces, noeuds = {}, {}
    for nom, coul, tri in lit(entree):
        pieces.setdefault("_".join(nom.split("_")[:2]), []).append((nom, coul, tri - places[nom]))
    for piece, corps in pieces.items():
        for nom, coul, tri in visibles(corps):
            noeuds.setdefault(piece, {}).setdefault("teinte" if nom.endswith("_t") else coul, []).append(
                np.stack([tri[..., 0], tri[..., 2], -tri[..., 1]], -1) / 1000)
    ecrit(noeuds, sortie)
    total = {}
    for piece, c in noeuds.items():
        o = piece.split("_")[0]
        total[o] = total.get(o, 0) + sum(len(t) for l in c.values() for t in l)
    print("triangles par objet :", total)


if __name__ == "__main__":
    main(*sys.argv[1:3])
