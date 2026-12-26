"""Convertit le kit de détails des maisons (3D Builds, export « built » en JSON) en modeles/details.glb.

    python3 outils/modele_details.py kit.json modeles/details.glb

Chaque corps s'appelle PIECE_partie ; toutes les parties d'une pièce vont dans un même nœud, autour de
l'origine de la pièce. Une partie en « _t » prend la teinte choisie par le jeu, en « _s » la même en plus sombre.
"""
import json, sys
import numpy as np
from modele_planche import ecrit, lit, visibles


def main(entree, sortie):
    d = json.load(open(entree))
    places = {b["id"].split("#")[1]: np.array(b["matrix"], float).reshape(4, 4).T[:3, 3] for b in d["bodies"]}
    pieces, noeuds = {}, {}
    for nom, coul, tri in lit(entree):  # Chaque pièce à part, posée sur sa propre origine.
        pieces.setdefault(nom.split("_")[0], []).append((nom, coul, tri - places[nom]))
    for piece, corps in pieces.items():
        for nom, coul, tri in visibles(corps):
            matiere = {"t": "teinte", "s": "sombre"}.get(nom.split("_")[-1], coul)
            noeuds.setdefault(piece, {}).setdefault(matiere, []).append(
                np.stack([tri[..., 0], tri[..., 2], -tri[..., 1]], -1) / 1000)
    ecrit(noeuds, sortie)


if __name__ == "__main__":
    main(*sys.argv[1:3])
