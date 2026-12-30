"""Dessine la Vallée des cascades : cartes/zones/vallee.json.

    python3 outils/vallee.py

Une carte comme celles de l'éditeur (voir scripts/carte.gd) : eau, relief, sentier peint, arbres, cabanes, pompe de NORMA.
Une fois retouchée dans l'éditeur, la retouche passe devant. Ne pas relancer si le fichier a été remplacé par celui de Po.
"""
import json
import math
import random
from pathlib import Path

X0, Z0, PAS, NX, NZ = -65.0, 22.0, 2.0, 66, 170
SAPIN_MAX = 150
rng = random.Random(62)
ajoute = []


def pose(genre, quoi, x, z, rot=0.0, **plus):
    ajoute.append({"id": len(ajoute) + 1, "genre": genre, "quoi": quoi, "x": round(x, 2), "z": round(z, 2), "rot": round(rot, 4), **plus})


def doux(a, b, x):
    t = min(1.0, max(0.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


# --- L'eau : du nord (la source) au sud (le grand lac) ---------------------------------
LACS = [(4, -64, 33, 23, 7.0), (0, -256, 13, 10, 4.0), (-38, -16, 9.5, 7, 3.2)]
COURS = [(0, -252), (-13, -234), (6, -210), (24, -188), (14, -160), (-10, -136), (-12, -112), (0, -84)]
CASCADES = [(0, -262, 0.0, 12, 20), (35, -66, -math.pi / 2, 11, 17), (-43, -172, math.pi / 2, 8, 13)]
for x, z, rx, rz, prof in LACS:
    pose("eau", "lac", x, z, rx=rx, rz=rz, prof=prof, monte=0.0)
pose("eau", "riviere", 0, -252, l=13, prof=3.6, monte=0.0, pts=[v for x, z in COURS for v in (x, z + 252)])
for x, z, rot, l, h in CASCADES:
    pose("eau", "cascade", x, z, rot, l=l, h=h, monte=0.0, muscle=1)

SENTIER = [(0, 6), (-8, -6), (-24, -28), (-38, -48), (-38, -78), (-31, -104), (-32, -136), (-24, -160), (-20, -184), (-26, -214), (-30, -236), (-22, -252)]


def au_trait(l, x, z):
    d = 1e9
    for (ax, az), (bx, bz) in zip(l, l[1:]):
        vx, vz = bx - ax, bz - az
        t = min(1, max(0, ((x - ax) * vx + (z - az) * vz) / (vx * vx + vz * vz)))
        d = min(d, math.hypot(x - ax - t * vx, z - az - t * vz))
    return d


def a_l_eau(x, z):
    d = au_trait(COURS, x, z) - 6.5
    for lx, lz, rx, rz, _ in LACS:
        d = min(d, (math.hypot((x - lx) / rx, (z - lz) / rz) - 1) * min(rx, rz))
    for cx, cz, rot, l, _ in CASCADES:  # Falaise et bassin.
        fx, fz = math.sin(rot), math.cos(rot)
        for k in (-14, -9, -4, 1, 6, 11):
            d = min(d, math.hypot(x - cx - fx * k, z - cz - fz * k) - l / 2 - 5.5)
    return d


# --- Le relief : la vallée monte vers la source, et ses flancs se relèvent --------------
relief, peinture = [], []
for j in range(NZ):
    for i in range(NX):
        x, z = X0 + i * PAS, Z0 - j * PAS
        bord = doux(64, 52, abs(x)) * doux(20, 6, z) * doux(-316, -288, z)
        h = 8.0 * doux(-90, -235, z) + 4.5 * doux(24, 46, abs(x)) * doux(0, -30, z)
        h += 1.1 * math.sin(x * 0.13 + z * 0.05) * math.sin(z * 0.09) * doux(4, 18, a_l_eau(x, z))
        if abs(h * bord) > 0.05:
            relief += [j * NX + i, round(h * bord, 2)]
        if au_trait(SENTIER, x, z) < 2.3 and a_l_eau(x, z) > 1.0:
            peinture += [j * NX + i, 4]

# --- Ce qu'on y trouve ------------------------------------------------------------------
pose("portail", "portail", 0, 10, math.pi, vers="monde")
pose("batiment", "bois", 27, -22, l=5, p=5, h=2, mur="ffde8c", toit="ed4540", pignon=True, camp=0)
pose("batiment", "bois", 43, -14, l=4, p=5, h=2, mur="b3e6d6", toit="338cc7", pignon=True, camp=0)
for quoi, x, z, rot in [("linge", 35, -10, 0.2), ("pique_nique", 17, -30, 0.4), ("parasol", 13, -33, 0), ("banc", -4, -34, math.pi), ("canard", 21, -36, 2.6), ("bois", 35, -25, 0.3),
                        ("puits", 20, -10, 0), ("fleurs", 22, -15, 0), ("fleurs", 32, -15, 0.5), ("barbecue", 21, -27, 0), ("nain", 38, -18, 0.5),
                        ("tronc", -45, -100, 0.6), ("champignon", -48, -106, 0), ("champignon", -45, -110, 0), ("gros_rocher", -8, -186, 0.4), ("rocher", -34, -198, 0),
                        ("rocher", 22, -238, 1), ("gros_rocher", 27, -243, 2), ("tente", -36, -222, 1.2), ("souche", -40, -216, 0)]:
    pose("objet", quoi, x, z, rot)
# La pompe de NORMA, qui met la vallée en bouteilles.
pose("batiment", "beton", 38, -122, l=5, p=5, h=5, mur="bdabe6", toit="e64d4d", pignon=False, camp=1)
for quoi, x, z, rot in [("tuyaux", 27, -116, 0.3), ("tuyaux", 26, -126, 1.2), ("mirador", 47, -108, 0), ("drapeau", 31, -109, 0), ("conteneur", 48, -134, 0), ("baril", 30, -130, 0), ("baril", 32, -131, 0),
                        ("sacs", 22, -112, 0.4), ("sacs", 21, -131, -0.3), ("pile_caisses", 41, -138, 0.2), ("caisse", 35, -137, 0.3)]:
    pose("objet", quoi, x, z, rot)
pose("objet", "danger", 24, -104, 0.3, dessous="POMPE DE NORMA\nCette eau est à nous", dessus="")
for x, z, t in [(25, -119, "0"), (24, -128, "0"), (34, -108, "0"), (42, -111, "3"), (30, -140, "0")]:
    pose("ennemi", t, x, z, -1.2)

pris = [(a["x"], a["z"], 7.5 if a["genre"] in ("batiment", "portail") else 3.6) for a in ajoute if a["genre"] != "eau"]
n = 0
for _ in range(6000):
    x, z = rng.uniform(-56, 56), rng.uniform(-292, 10)
    if n == SAPIN_MAX:
        break
    if a_l_eau(x, z) < 3.5 or au_trait(SENTIER, x, z) < 4.2 or (abs(x) < 14 and z > -4) or (18 < x < 52 and -142 < z < -103):
        continue
    if rng.random() > 0.25 + 0.75 * doux(18, 44, abs(x)) or any(math.hypot(x - a, z - b) < r for a, b, r in pris):
        continue
    pris.append((x, z, 3.4))
    pose("objet", "sapin" if rng.random() < 0.65 + 0.3 * doux(-100, -200, z) - 0.2 else "arbre", x, z, rng.uniform(0, 6.28))
    n += 1

d = {"version": 1, "nom": "Vallée des cascades", "date": 0, "zone": "vallee", "theme": "prairie", "bouge": {}, "enleve": [], "ajoute": ajoute,
     "relief": {"sol": relief, "plaine": []}, "peinture": {"sol": peinture, "plaine": []}}
ici = Path(__file__).resolve().parent.parent / "cartes/zones/vallee.json"
ici.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")
print(len(ajoute), "choses,", n, "arbres")
