"""Affiche « longitude latitude vitesse » (en nœuds) chaque seconde le long de trajet.txt, à 29 km/h."""
import math
import pathlib

VITESSE = 8.0
points = [
    tuple(map(float, l.split()))
    for l in (pathlib.Path(__file__).parent / "trajet.txt").read_text(encoding="utf-8").splitlines()
    if not l.startswith("#")
]
reste = 0.0
for (a, b), (c, d) in zip(points, points[1:]):
    l = math.hypot((c - a) * 111_195, (d - b) * 111_195 * math.cos(math.radians(a)))
    while reste < l:
        k = reste / l
        print(f"{b + (d - b) * k:.7f} {a + (c - a) * k:.7f} {VITESSE * 1.944:.1f}", flush=True)
        reste += VITESSE
    reste -= l
