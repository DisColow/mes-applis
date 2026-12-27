"""Convertit l'automate dessiné dans 3D Builds (export « built » en JSON) en modeles/automate.glb.

    python3 outils/modele_automate.py automate.json modeles/automate.glb

Un nœud par os, dessiné autour de sa propre articulation, et placé où il est au repos. Seul le côté
gauche est écrit : automate.gd le retourne pour le droit. Les faces cachées d'un même os sont retirées.
"""
import base64, json, sys
import numpy as np
from modele_planche import tableau, visibles, ecrit

OS = [("bassin", "bassin"), ("hanche", "hanche"), ("ventre", "ventre"), ("torse", "torse"), ("cape4", "cape4"), ("tete", "tete"), ("machoire", "machoire"),
      ("bras_epaule", "muscle_bras"), ("biceps", "muscle_bras"), ("bras", "bras"),
      ("avbras_coque", "muscle_avbras"), ("avbras_manchette", "muscle_avbras"), ("avbras", "avbras"), ("main", "main"),
      ("cuisseau", "muscle_cuisse"), ("cuisse", "cuisse"), ("tibia_mollet", "muscle_tibia"), ("tibia_botte", "muscle_tibia"),
      ("tibia", "tibia"), ("pied", "pied"), ("orteils", "orteils")]
PLI = np.cos(np.radians(40))  # Au-delà, l'arête reste vive.


def jeu(p):
    """Il regardait vers -Y avec Z en haut ; dans le jeu, vers -Z avec Y en haut. Et des mètres."""
    return np.stack([-p[..., 0], p[..., 2], p[..., 1]], -1) / 1000


def normales(t):
    """Une normale par coin : la moyenne des faces voisines qui ne font pas d'arête vive avec la sienne."""
    f = np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0])
    u = f / np.linalg.norm(f, axis=1, keepdims=True)
    cles = np.round(t.reshape(-1, 3), 1)
    _, rang = np.unique(cles, axis=0, return_inverse=True)
    rang = rang.reshape(-1)
    voisins = {}
    for coin, r in enumerate(rang):
        voisins.setdefault(r, []).append(coin // 3)
    n = np.empty((len(t) * 3, 3))
    for coin, r in enumerate(rang):
        v = np.unique(voisins[r])
        g = f[v[u[v] @ u[coin // 3] > PLI]].sum(0)
        n[coin] = g / np.linalg.norm(g)
    return n


def main(entree, sortie):
    d = json.load(open(entree))
    groupes, places = {}, {}
    for b in d["bodies"]:
        nom = b["id"].split("#")[1]
        if nom.endswith("_d"):
            continue
        nom = nom[:-2] if nom.endswith("_g") else nom
        os_ = next((o for debut, o in OS if nom.startswith(debut)), nom)
        f = d["shapes"][b["shape"]]
        i = tableau(f["indices"], "<u4", 3)
        t = tableau(f["positions"], "<f4", 3)[i].astype(float)
        nt = tableau(f["normals"], "<f4", 3)[i].mean(1)
        envers = (np.cross(t[:, 1] - t[:, 0], t[:, 2] - t[:, 0]) * nt).sum(1) < 0
        t[envers] = t[envers][:, ::-1]
        groupes.setdefault(os_, []).append((nom, b["color"], t))
        places[os_] = jeu(np.array(b["matrix"][12:15], float)).tolist()
    noeuds = {}
    for o, corps in groupes.items():
        for _, coul, tri in visibles(corps):
            if len(tri):
                noeuds.setdefault(o, {}).setdefault(coul, []).append((jeu(tri), jeu(normales(tri) * 1000).reshape(-1, 3)))
    ecrit(noeuds, sortie, places)


if __name__ == "__main__":
    main(*sys.argv[1:3])
