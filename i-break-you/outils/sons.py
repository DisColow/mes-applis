"""Fabrique tous les sons du jeu (aucun enregistrement, tout est calculé).
Usage : python3 outils/sons.py   (il faut numpy et ffmpeg)"""
import subprocess, wave
from pathlib import Path
import numpy as np

F = 22050
D = Path(__file__).resolve().parent.parent / "sons"
rng = np.random.default_rng(7)

def t(d): return np.arange(int(F * d)) / F
def bruit(d): return rng.uniform(-1, 1, int(F * d))
def grave(x, a):                       # filtre passe-bas simple
    n = max(1, int(1 / a)); return np.convolve(x, np.ones(n) / n, "same")
def glisse(d, f0, f1): return np.sin(2 * np.pi * np.cumsum(np.geomspace(f0, f1, int(F * d))) / F)
def ecrit(nom, x, v=0.9, boucle=False):
    x = x / (np.abs(x).max() + 1e-9) * v
    n = 0 if boucle else min(len(x), 200)
    if n: x[-n:] *= np.linspace(1, 0, n)
    with wave.open(str(D / f"{nom}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(F)
        w.writeframes((x * 32767).astype("<i2").tobytes())

ecrit("baffe", glisse(.22, 260, 45) * np.exp(-t(.22) * 14) + .6 * grave(bruit(.22), .3) * np.exp(-t(.22) * 40))
ecrit("vent", grave(bruit(.2), .15) * np.sin(np.pi * t(.2) / .2) ** 2, .4)
x = grave(bruit(.7), .12) * np.exp(-t(.7) * 6)
for _ in range(14):
    i = int(rng.uniform(0, .5) * F); c = grave(bruit(.06), .3) * np.exp(-t(.06) * 60); x[i:i + len(c)] += c * .5
ecrit("casse", x)
ecrit("boum", glisse(1.3, 110, 24) * np.exp(-t(1.3) * 3) + 1.3 * grave(bruit(1.3), .05) * np.exp(-t(1.3) * 3.2))
ecrit("ting", (np.sin(2 * np.pi * 2300 * t(.25)) + .5 * np.sin(2 * np.pi * 3710 * t(.25))) * np.exp(-t(.25) * 22), .5)
ecrit("tir", grave(bruit(.12), .5) * np.exp(-t(.12) * 45), .5)
ecrit("roquette", grave(bruit(.6), .2) * np.exp(-t(.6) * 5), .6)
ecrit("saut", glisse(.18, 180, 420) * np.exp(-t(.18) * 8), .4)
ecrit("clic", glisse(.07, 700, 1100) * np.exp(-t(.07) * 40), .5)
f = 78 + 22 * np.sin(2 * np.pi * 3.1 * t(1.1)) - 25 * t(1.1)      # Le rot
p = 2 * np.pi * np.cumsum(f) / F
x = np.sign(np.sin(p)) * (1 + .7 * np.sin(2 * np.pi * 27 * t(1.1))) + .8 * grave(bruit(1.1), .2)
ecrit("rot", grave(x, .12) * np.minimum(1, t(1.1) * 30) * np.exp(-t(1.1) * 1.6), .9)
x = grave(bruit(2.4), .1) * (1 + np.sin(2 * np.pi * np.cumsum(np.interp(t(2.4), [0, 1, 2.4], [3, 8, 4])) / F))
ecrit("toupie", x * np.minimum(1, (2.4 - t(2.4)) * 2), .6)
x = np.zeros(int(F * .5))
for i, n in enumerate([784, 1175]):
    a = int(i * .1 * F); s = t(.35); x[a:a + len(s)] += np.sin(2 * np.pi * n * s) * np.exp(-s * 10)
ecrit("pret", x, .5)
x = sum(np.sign(np.sin(2 * np.pi * f * t(1.0))) / k for k, f in enumerate([70, 105, 141], 1))   # Moteur de la planche, en boucle
x = grave(x, .12) + .35 * np.sin(2 * np.pi * 420 * t(1.0)) * (1 + .5 * np.sin(2 * np.pi * 8 * t(1.0)))
with wave.open(str(D / "planche.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(F); w.writeframes((x / np.abs(x).max() * 20000).astype("<i2").tobytes())
x = np.zeros(int(F * 1.7)); foule = np.random.default_rng(3)       # Une foule qui s'enfuit en criant
for _ in range(46):
    d = foule.uniform(.3, .9); i = int(foule.uniform(0, .75) * F); h = foule.uniform(330, 900)
    c = glisse(d, h * foule.uniform(1.1, 1.5), h * .7) * (1 + .4 * np.sin(2 * np.pi * foule.uniform(5, 9) * t(d)))
    c = (c + .4 * np.sign(c)) * np.sin(np.pi * t(d) / d); x[i:i + len(c)] += c[:len(x) - i]
ecrit("foule", grave(x, .3), .6)
ecrit("sol", glisse(2.6, 70, 18) * np.exp(-t(2.6) * 1.3) + 1.6 * grave(bruit(2.6), .035) * np.exp(-t(2.6) * 1.2) + .4 * grave(bruit(2.6), .2) * np.exp(-t(2.6) * 3))
f = 620 + 330 * np.sin(np.pi * t(.5) / .5)
p = 2 * np.pi * np.cumsum(f) / F
ecrit("miaou", (np.sin(p) + .5 * np.sin(2 * p) + .3 * np.sin(3 * p)) * np.sin(np.pi * t(.5) / .5), .6)
notes = [392, 523, 659, 784, 1047]; x = np.zeros(int(F * .9))
for i, n in enumerate(notes):
    a = int(i * .09 * F); s = t(.45); x[a:a + len(s)] += np.sign(np.sin(2 * np.pi * n * s)) * np.exp(-s * 7)
ecrit("niveau", grave(x, .4), .6)
f = np.interp(t(1.0), [0, 1], [900, 240])
ecrit("envol", np.sin(2 * np.pi * np.cumsum(f) / F) * np.linspace(1, 0, int(F * 1.0)), .4)

# Fanfare pataude en boucle : tuba « poum-pah » et mélodie un peu bête.
noire = 60 / 124; mesures = 16; total = int(noire * 4 * mesures * F); m = np.zeros(total + F)
def note(f, debut, duree, v, forme):
    s = t(duree); p = 2 * np.pi * f * s
    if forme == "tuba": y = np.sin(p) + .45 * np.sin(2 * p) + .2 * np.sin(3 * p); e = np.minimum(1, s * 60) * np.exp(-s * 5)
    elif forme == "pah": y = np.sin(p) + .3 * np.sin(3 * p); e = np.minimum(1, s * 90) * np.exp(-s * 16)
    else: y = np.sin(p + .15 * np.sin(2 * np.pi * 5.5 * s)) + .35 * np.sin(2 * p) + .18 * np.sin(3 * p); e = np.minimum(1, s * 50) * np.minimum(1, (duree - s) * 20) * .8
    a = int(debut * F); m[a:a + len(s)] += v * y * e
hz = lambda k: 440 * 2 ** ((k - 69) / 12)
accords = [(48, 52, 55), (48, 52, 55), (53, 57, 60), (48, 52, 55), (55, 59, 62), (55, 59, 62), (48, 52, 55), (55, 59, 62),
           (45, 48, 52), (45, 48, 52), (53, 57, 60), (53, 57, 60), (55, 59, 62), (55, 59, 65), (48, 52, 55), (48, 52, 55)]
chant = [(0, 72, 1), (1, 72, .5), (1.5, 74, .5), (2, 76, 1), (3, 72, 1), (4, 79, 1.5), (5.5, 76, .5), (6, 72, 2),
         (8, 77, 1), (9, 77, .5), (9.5, 76, .5), (10, 74, 1), (11, 72, 1), (12, 76, 2), (15, 67, 1),
         (16, 74, 1), (17, 74, .5), (17.5, 76, .5), (18, 77, 1), (19, 74, 1), (20, 79, 1.5), (21.5, 77, .5), (22, 74, 2),
         (24, 76, 1), (25, 74, 1), (26, 72, 1), (27, 76, 1), (28, 74, 3),
         (32, 76, .5), (32.5, 76, .5), (33, 76, 1), (34, 72, 1), (35, 69, 1), (36, 76, .5), (36.5, 76, .5), (37, 76, 1), (38, 81, 2),
         (40, 77, .5), (40.5, 77, .5), (41, 77, 1), (42, 72, 1), (43, 69, 1), (44, 81, 1), (45, 79, 1), (46, 77, 2),
         (48, 79, 1), (49, 77, 1), (50, 74, 1), (51, 71, 1), (52, 79, 1), (53, 77, 1), (54, 74, 1), (55, 71, 1), (56, 72, 1.5), (57.5, 67, .5), (58, 72, 3)]
for i, (a, b, c) in enumerate(accords):
    for k in range(4):
        d = (i * 4 + k) * noire
        if k % 2 == 0: note(hz((a if k == 0 else c - 12) - 12), d, noire * .9, .9, "tuba")
        else:
            for x_ in (a + 12, b + 12, c + 12): note(hz(x_), d, noire * .5, .2, "pah")
for d, k, l in chant: note(hz(k), d * noire, l * noire * .92, .34, "chant")
m[:F] += m[total:total + F]; ecrit("musique", m[:total], .6)
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", D / "musique.wav", "-c:a", "libvorbis", "-q:a", "3", D / "musique.ogg"], check=True)
(D / "musique.wav").unlink()

# La machine : aspiration, pièce arrachée, avertisseur. (Hasard à part : les autres sons ne changent pas.)
rng = np.random.default_rng(12)
d = 2.7; e = np.minimum(1, t(d) * 3) * np.minimum(1, (d - t(d)) * 4)
f = np.interp(t(d), [0, .5, 2.3, d], [90, 210, 230, 80])
ecrit("aspire", (grave(bruit(d), .25) * 1.4 + .35 * np.sin(2 * np.pi * np.cumsum(f) / F) + .2 * np.sin(6 * np.pi * np.cumsum(f) / F)) * e, .55)
x = glisse(.6, 900, 130) * np.exp(-t(.6) * 6) * (.6 + .4 * np.sign(np.sin(2 * np.pi * 38 * t(.6)))) + .8 * grave(bruit(.6), .4) * np.exp(-t(.6) * 11)
i = int(.12 * F); x[i:] += np.sin(2 * np.pi * 180 * t(.6)[:len(x) - i]) * np.exp(-t(.6)[:len(x) - i] * 16)
ecrit("arrache", x)
ecrit("alarme", np.sign(np.sin(2 * np.pi * np.cumsum(np.where((t(.75) * 5.4).astype(int) % 2, 466, 370)) / F)) * np.minimum(1, (.75 - t(.75)) * 12), .35)

# Les voix des dialogues : une syllabe de charabia par personnage, répétée en changeant de hauteur.
def syllabe(nom, f0, formants, d, chute, souffle=.05):
    s = t(d); p = np.cumsum(f0 * (1 - chute * s / d)) / F
    x = 2 * (p % 1) - 1 + souffle * bruit(d)
    y = np.zeros_like(x)
    for fr, q, g in formants:                     # Un résonateur par formant : la « bouche ».
        w = 2 * np.pi * fr / F; r = np.exp(-np.pi * fr / q / F); a = b = 0.0
        for i, v in enumerate(x):
            c = v + 2 * r * np.cos(w) * a - r * r * b; b, a = a, c; y[i] += g * c * (1 - r)
    ecrit(nom, y * np.minimum(1, s * 90) * np.minimum(1, (d - s) * 45), .6)
syllabe("voix_ibrek", 92, [(620, 5, 1), (1050, 6, .7), (2300, 7, .2)], .12, .25, .2)
syllabe("voix_odile", 265, [(480, 6, 1), (2100, 8, .8), (2900, 9, .3)], .075, -.12)
syllabe("voix_plinthe", 150, [(330, 7, 1), (1500, 14, 1), (2600, 12, .5)], .085, 0)
d = 1.5; s = t(d)                                                  # Le cri de Tarzan, en beaucoup moins bien
f = np.interp(s, [0, .3, .42, .55, .7, .85, 1.0, 1.15, 1.5], [330, 340, 520, 380, 560, 400, 540, 360, 300]) * (1 + .03 * np.sin(2 * np.pi * 11 * s))
p = 2 * np.pi * np.cumsum(f) / F
x = (np.sin(p) + .7 * np.sin(2 * p) + .5 * np.sin(3 * p) + .25 * np.sin(5 * p)) * (1 + .3 * np.sin(2 * np.pi * 7 * s))
ecrit("tarzan", np.tanh(x) * np.minimum(1, s * 14) * np.minimum(1, (d - s) * 5), .55)
syllabe("voix_josette", 212, [(720, 6, 1), (1750, 7, .8), (3100, 9, .35)], .1, .16, .16)  # À la fin : le tirage des autres ne bouge pas.
s = t(3.0)                                                         # La cloche de Chutt
ecrit("cloche", sum(g * np.sin(2 * np.pi * 196 * r * s) * np.exp(-s * v) for r, g, v in [(.5, .7, .9), (1, 1, 1.2), (1.19, .6, 1.8), (1.5, .4, 2.4), (2, .5, 2.8), (2.74, .3, 4.5), (4.1, .2, 8)]), .8)
s = t(2.6)                                                         # La note de Philomène : vingt ans d'attente, un quart de ton à côté
f = np.interp(s, [0, .25, .9, 1.3, 2.1, 2.6], [540, 700, 712, 775, 742, 800]) * (1 + .05 * np.sin(2 * np.pi * 6.3 * s) * np.minimum(1, s * 2))
p = 2 * np.pi * np.cumsum(f) / F
ecrit("chant", np.tanh((np.sin(p) + .6 * np.sin(2 * p) + .45 * np.sin(3 * p) + .2 * np.sin(5 * p)) * 1.2) * np.minimum(1, s * 7) * np.minimum(1, (2.6 - s) * 4), .6)
craie = np.random.default_rng(12); s = t(.09)                      # La craie sur l'ardoise de Philomène
ecrit("voix_philomene", (grave(craie.uniform(-1, 1, len(s)), .6) - grave(craie.uniform(-1, 1, len(s)), .2)) * np.sin(np.pi * s / .09) + .12 * np.sin(2 * np.pi * 2900 * s) * np.exp(-s * 40), .4)
syllabe("voix_diva", 330, [(800, 6, 1), (1300, 7, .9), (2900, 9, .5)], .12, -.1, .08)
# La panne d'Ibrek : l'échappement qui ralentit, puis le ressort qui saute.
ecrit("tic", (np.sin(2 * np.pi * 3100 * t(.05)) + .8 * np.sin(2 * np.pi * 1450 * t(.05)) + .5 * np.random.default_rng(11).uniform(-1, 1, len(t(.05)))) * np.exp(-t(.05) * 110), .6)
s = t(.95); f = (190 + 240 * s) * (1 + .22 * np.sin(2 * np.pi * (17 - 7 * s) * s))
ecrit("boing", (np.sin(2 * np.pi * np.cumsum(f) / F) + .45 * np.sin(4 * np.pi * np.cumsum(f) / F)) * np.exp(-s * 3.6), .8)
# Un plongeon : la claque sur l'eau, la gerbe qui retombe, puis trois grosses bulles.
eau = np.random.default_rng(31); s = t(.95); n = lambda a: grave(eau.uniform(-1, 1, len(s)), a)
x = 1.5 * n(.3) * np.exp(-s * 16) + .75 * (n(.7) - n(.12)) * np.exp(-((s - .16) / .16) ** 2) + .3 * n(.5) * np.exp(-s * 5)
for debut, f0, g in [(.05, 190, 1.0), (.3, 300, .5), (.44, 420, .32)]:
    i = int(debut * F); q = s[:len(s) - i]
    x[i:] += g * np.sin(2 * np.pi * np.cumsum(f0 * (1 + 2.6 * q)) / F) * np.exp(-q * 15) * np.minimum(1, q * 200)
ecrit("plouf", x, .85)
# Une cascade, qui boucle sans couture : le bruit se referme sur lui-même par un fondu.
chute = np.random.default_rng(60); d = 2.6; s = t(d + .4); brut = lambda a: grave(chute.uniform(-1, 1, len(s)), a)
x = 1.6 * brut(.06) + .55 * brut(.35) + .16 * brut(.9); k = int(.4 * F); w = np.linspace(0, 1, k)
x = np.concatenate([x[-k:] * np.sqrt(1 - w) + x[:k] * np.sqrt(w), x[k:-k]])
ecrit("cascade", x, .7, True)

# --- La course-poursuite ----------------------------------------------------------
d = 2.0                                                            # Le broyeur, en boucle : moteur, chaînes et dents
x = sum(np.sign(np.sin(2 * np.pi * f * t(d))) / k for k, f in enumerate([31, 46.5, 62], 1))
x = grave(x, .06) * (1 + .5 * np.sin(2 * np.pi * 5 * t(d)))
g = np.random.default_rng(11); b = grave(g.uniform(-1, 1, int(F * d)), .12)
x = x + 1.4 * b * (np.sin(2 * np.pi * 9 * t(d)) > 0) + .25 * np.sin(2 * np.pi * 510 * t(d)) * (np.sin(2 * np.pi * 9 * t(d)) > .8)
with wave.open(str(D / "broyeur.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(F); w.writeframes((x / np.abs(x).max() * 22000).astype("<i2").tobytes())
d = 1.7                                                            # Son rugissement : un hippopotame dans un tuyau
f = np.interp(t(d), [0, .25, 1.0, d], [70, 128, 96, 48]) * (1 + .05 * np.sin(2 * np.pi * 23 * t(d)))
p = 2 * np.pi * np.cumsum(f) / F
x = np.sign(np.sin(p)) + .7 * np.sign(np.sin(1.5 * p)) + .9 * grave(g.uniform(-1, 1, int(F * d)), .2)
ecrit("rugit", grave(x, .1) * (1 + .5 * np.sin(2 * np.pi * 17 * t(d))) * np.minimum(1, t(d) * 14) * np.minimum(1, (d - t(d)) * 2.4), .95)
x = 1.2 * glisse(.5, 190, 38) * np.exp(-t(.5) * 9)                 # Les mâchoires qui claquent
for i, v in [(0, 1.0), (.045, .7)]:
    a = int(i * F); c = grave(g.uniform(-1, 1, int(F * .12)), .5) * np.exp(-t(.12) * 45); x[a:a + len(c)] += v * c[:len(x) - a]
ecrit("croc", x, .95)
