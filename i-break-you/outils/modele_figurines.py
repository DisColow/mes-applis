"""Convertit les figurines dessinées dans 3D Builds (export « built » en JSON) en modeles/figurines.glb.

    python3 outils/dessin_figurines.py DOSSIER       # écrit les fichiers à ouvrir dans 3D Builds
    python3 outils/modele_figurines.py figurines.json modeles/figurines.glb

Un corps s'appelle figure_piece, avec _t ou _s à la fin si le jeu choisit sa teinte (claire ou sombre).
Chaque figure devient un nœud ; ce qui se retire (le formulaire de l'employé) a le sien.
Un millimètre de figurine fait deux centimètres dans le jeu, et le visage regarde vers -Z.
"""
import sys
import numpy as np
from modele_planche import ecrit, lit, visibles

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
            matiere = {"_t": "claire", "_s": "sombre"}.get(nom[-2:], coul)
            g = f + "_formulaire" if piece.startswith("formulaire") else f
            if f == "recrue" and piece in ("lunettes", "moustache", "cravate"):
                g = "recrue_visage"
            t = np.stack([dx - tri[..., 0], tri[..., 2], tri[..., 1]], -1) * ECHELLE
            noeuds.setdefault(g, {}).setdefault(matiere, []).append(t)
    ecrit(noeuds, sortie)


if __name__ == "__main__":
    main(*sys.argv[1:3])
