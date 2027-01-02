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

SENTIER = [(0, 6), (-8, -6), (-24, -28), (-38, -48), (-38, -78), (-31, -104), (-27, -136), (-15, -166), (-14, -188), (-24, -214), (-27, -236), (-17, -252)]


def dans_l_eau(x, z):
    """Ce que le sentier évite : l'eau elle-même, pas toute la falaise."""
    d = au_trait(COURS, x, z) - 6.5
    for lx, lz, rx, rz, _ in LACS:
        d = min(d, (math.hypot((x - lx) / rx, (z - lz) / rz) - 1) * min(rx, rz))
    return d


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


# --- Le relief : une vallée creusée dans la montagne, jusqu'aux parois du carton ---------
def bruit(graine):
    """Un bruit doux, entre -1 et 1."""
    g = random.Random(graine)
    v = [[g.uniform(-1, 1) for _ in range(64)] for _ in range(64)]

    def lis(x, z):
        i, j = math.floor(x), math.floor(z)
        u, w = doux(0, 1, x - i), doux(0, 1, z - j)
        a, b = v[j % 64], v[(j + 1) % 64]
        return (a[i % 64] * (1 - u) + a[(i + 1) % 64] * u) * (1 - w) + (b[i % 64] * (1 - u) + b[(i + 1) % 64] * u) * w
    return lambda x, z, pas: lis(x / pas, z / pas) * 0.62 + lis(x / pas * 2.1 + 7, z / pas * 2.1) * 0.28 + lis(x / pas * 4.3, z / pas * 4.3 + 3) * 0.1


B1, B2 = bruit(4), bruit(9)
PLATS = [(0, 9, 11), (30, -19, 19), (36, -122, 17), (-38, -218, 9)]  # Le portail, les cabanes, la pompe, la tente : (x, z, rayon).


def libre(x, z):
    """À combien de mètres de ce qui doit rester plat."""
    d = min(a_l_eau(x, z) - 3.0, au_trait(SENTIER, x, z) - 4.0)
    for a, b, r in PLATS:
        d = min(d, math.hypot(x - a, z - b) - r)
    return d


def pluie(h, gouttes):
    """Des gouttes qui arrachent et déposent : la même recette que scripts/erosion.gd."""
    g = random.Random(3)
    for _ in range(gouttes):
        x, z = g.uniform(1, NX - 2.01), g.uniform(1, NZ - 2.01)
        dx = dz = porte = 0.0
        vite = eau = 1.0
        for _ in range(40):
            i, j = int(x), int(z)
            u, w, k = x - i, z - j, j * NX + i
            a, b, c, d = h[k], h[k + 1], h[k + NX], h[k + NX + 1]
            dx = dx * 0.08 - ((b - a) * (1 - w) + (d - c) * w) / PAS * 0.92
            dz = dz * 0.08 - ((c - a) * (1 - u) + (d - b) * u) / PAS * 0.92
            n = math.hypot(dx, dz)
            if n < 1e-4:
                break
            dx, dz = dx / n, dz / n
            avant = (a * (1 - u) + b * u) * (1 - w) + (c * (1 - u) + d * u) * w
            x, z = x + dx, z + dz
            if not (1 <= x < NX - 2 and 1 <= z < NZ - 2):
                break
            i2, j2 = int(x), int(z)
            u2, w2, k2 = x - i2, z - j2, j2 * NX + i2
            bas = (h[k2] * (1 - u2) + h[k2 + 1] * u2) * (1 - w2) + (h[k2 + NX] * (1 - u2) + h[k2 + NX + 1] * u2) * w2 - avant
            peut = max(-bas / PAS, 0.02) * vite * eau * 4
            if porte > peut or bas > 0:
                met = min(bas, porte) if bas > 0 else (porte - peut) * 0.28
            else:
                met = -min((peut - porte) * 0.3, -bas)
            porte -= met
            for q, p in ((k, (1 - u) * (1 - w)), (k + 1, u * (1 - w)), (k + NX, (1 - u) * w), (k + NX + 1, u * w)):
                h[q] += met * p
            vite = math.sqrt(max(0.04, vite * vite - bas * 0.35))
            eau *= 0.98
    return h


def colline(x, z, large=1.0):
    """À peu près ce que le jeu ajoute autour d'une cascade (Eau._adosse) : pour n'y planter que là où ça tient."""
    y = 0.0
    for cx, cz, rot, l, h in CASCADES:
        dx, dz = x - cx, z - cz
        qx, qz = dx * math.cos(rot) - dz * math.sin(rot), dx * math.sin(rot) + dz * math.cos(rot)
        e = math.hypot(max(abs(qx) - l / 2 - 5.2, 0), max(-15 - qz, max(qz, 0) * 1.5))
        t = max(0.0, 1 - e / (h * 1.15 + 9) / large)
        y = max(y, (h + 2) * (1 - (1 - t) ** 1.5) * doux(0.8, 4.5, a_l_eau(x, z)))
    return y


relief, peinture, sol = [], [], []
for j in range(NZ):
    for i in range(NX):
        x, z = X0 + i * PAS, Z0 - j * PAS
        fond = 9.0 * doux(-90, -245, z) + 1.0 * math.sin(x * 0.13 + z * 0.05) * math.sin(z * 0.09) * doux(4, 18, a_l_eau(x, z))
        d = libre(x, z)
        mur = max(abs(x) - 64, z - 21, -315 - z)  # Négatif dedans.
        creux = 0.5 + 0.5 * B2(x, z, 46)  # Par endroits, la montagne s'ouvre et l'herbe va jusqu'au carton.
        haut = 13 + 20 * doux(0.25, 0.75, creux) + 9 * (1 - abs(B1(x, z, 24))) * doux(0.3, 0.6, creux)
        h = haut * doux(0, 25, d + 5 * B1(x, z, 15)) ** 1.25 * doux(-40, -6, mur + 6 * B1(x, z, 30))
        h *= 0.16 + 0.84 * doux(0.30, 0.52, creux)
        marche = 7.5 + 2 * B2(x, z, 60)  # En gradins : une paroi, un replat herbeux, une paroi.
        t = h / marche
        h += (marche * (math.floor(t) + doux(0.38, 0.92, t % 1)) - h) * 0.85 * doux(2, 7, h)
        sol.append(max(0.0, fond + h))
sol = pluie(sol, 26000)
for _ in range(2):  # Un coup de chiffon.
    sol = [sol[k] if k % NX in (0, NX - 1) or k < NX or k >= NX * (NZ - 1) else 0.6 * sol[k] + 0.1 * (sol[k - 1] + sol[k + 1] + sol[k - NX] + sol[k + NX]) for k in range(NX * NZ)]


def pente(x, z):
    k = min(NZ - 2, max(1, round((Z0 - z) / PAS))) * NX + min(NX - 2, max(1, round((x - X0) / PAS)))
    f = [sol[q] + colline(X0 + q % NX * PAS, Z0 - q // NX * PAS) for q in (k - 1, k + 1, k - NX, k + NX)]
    return math.hypot(f[1] - f[0], f[3] - f[2]) / (2 * PAS)


for _ in range(12):  # Près des parois, tout se grimpe : Po veut pouvoir toucher le carton.
    for k in [*range(NX * NZ), *reversed(range(NX * NZ))]:
        i, j = k % NX, k // NX
        x, z = X0 + i * PAS, Z0 - j * PAS
        if max(abs(x) - 64, z - 21, -315 - z) < -16:
            continue
        raide = 1.3 + 0.25 * B2(x, z, 40)
        for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
            if 0 <= i + di < NX and 0 <= j + dj < NZ:
                sol[k] = min(sol[k], sol[k + di + dj * NX] + raide * PAS * math.hypot(di, dj))
for k, y in enumerate(sol):
    x, z = X0 + k % NX * PAS, Z0 - k // NX * PAS
    if y > 0.05:
        relief += [k, round(min(y, 40), 2)]
    if au_trait(SENTIER, x, z) < 2.3 and dans_l_eau(x, z) > 2.5:
        peinture += [k, 4]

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
    if max(pente(x + a, z + b) for a, b in ((0, 0), (2.2, 0), (-2.2, 0), (0, 2.2), (0, -2.2))) > 0.5 or colline(x, z, 1.3) > 0.5 or a_l_eau(x, z) < 3.5 or au_trait(SENTIER, x, z) < 4.2 or (abs(x) < 14 and z > -4) or (18 < x < 52 and -142 < z < -103):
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
