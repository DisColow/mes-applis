#!/usr/bin/env python3
"""Peint l'image du monde dans un carton : les quatre murs du sous-sol, son plafond, le bois de la table et les
impressions du carton. Tout tient dans une seule planche, images/carton/planche.png, lue par scripts/carton.gd.

    python3 outils/dessin_carton.py
"""
import random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ICI = Path(__file__).resolve().parent.parent
S = 2  # Dessiné deux fois trop grand, puis réduit.
L, H = 1024, 512
rng = random.Random(7)

MUR = (104, 126, 150)
JOINT = (92, 112, 136)
BOIS = (150, 104, 74)
BOIS_S = (108, 74, 62)
METAL = (150, 160, 172)
ENCRE = (58, 56, 82)
COULEURS = [(204, 92, 78), (224, 168, 78), (96, 152, 142), (132, 118, 176), (208, 196, 170), (92, 128, 176), (176, 112, 128), (134, 160, 98)]


def teinte(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


class Mur:
    def __init__(self):
        self.i = Image.new("RGB", (L * S, H * S), MUR)
        self.d = ImageDraw.Draw(self.i)
        for y in range(0, H, 16):  # Des parpaings.
            for x in range(-32, L, 44):
                x0 = x + (22 if y // 16 % 2 else 0)
                self.r(x0, y, x0 + 44, y + 16, teinte(MUR, rng.uniform(0.93, 1.06)), JOINT)

    def r(self, x0, y0, x1, y1, c, bord=None, rayon=0):
        self.d.rounded_rectangle([x0 * S, y0 * S, x1 * S, y1 * S], rayon * S, fill=c, outline=bord, width=S)

    def o(self, x, y, rx, ry, c, bord=None):
        self.d.ellipse([(x - rx) * S, (y - ry) * S, (x + rx) * S, (y + ry) * S], fill=c, outline=bord, width=S)

    def p(self, pts, c):
        self.d.polygon([(x * S, y * S) for x, y in pts], fill=c)

    def t(self, pts, c, e):
        self.d.line([(x * S, y * S) for x, y in pts], fill=c, width=int(e * S), joint="curve")

    def tuyau(self, pts, c, e):
        self.t(pts, teinte(c, 0.6), e + 3)
        self.t(pts, c, e)
        self.t([(x, y - e * 0.25) for x, y in pts], teinte(c, 1.25), e * 0.25)

    def etagere(self, x0, x1, ys):
        for x in (x0, x1 - 7):
            self.r(x, ys[0] - 40, x + 7, H, BOIS_S)
        for y in ys:
            self.r(x0 + 6, y - 58, x1 - 6, y, teinte(MUR, 0.72))
            x = x0 + 12
            while x < x1 - 34:
                w = rng.randint(18, 40)
                h = rng.randint(22, 50)
                c = rng.choice(COULEURS)
                genre = rng.random()
                if genre < 0.35:  # Une boîte, avec son étiquette.
                    self.r(x, y - h, x + w, y, c, teinte(c, 0.6))
                    self.r(x + w * 0.25, y - h * 0.7, x + w * 0.75, y - h * 0.4, (232, 224, 204))
                elif genre < 0.7:  # Un pot de peinture.
                    self.r(x, y - h, x + w, y, METAL, teinte(METAL, 0.6), 2)
                    self.r(x, y - h * 0.75, x + w, y - h * 0.25, c)
                    self.r(x - 1, y - h - 3, x + w + 1, y - h + 2, teinte(METAL, 1.2))
                else:  # Un bocal.
                    self.r(x, y - h, x + w * 0.8, y, (150, 190, 190), teinte((150, 190, 190), 0.6), 5)
                    self.r(x + 3, y - h * 0.6, x + w * 0.8 - 3, y - 3, teinte(c, 0.9), None, 3)
                    self.r(x + 1, y - h - 5, x + w * 0.8 - 1, y - h + 2, (196, 150, 82))
                x += w + rng.randint(2, 9)
            self.r(x0, y, x1, y + 8, BOIS, BOIS_S)

    def fini(self, clair):
        """Flou, comme au fond d'une photo, puis la lumière de l'ampoule : claire au milieu, sombre dans les coins."""
        i = self.i.resize((L, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(2.4))
        nuit = Image.new("RGB", (L, H), (44, 48, 86))
        m = Image.new("L", (L // 8, H // 8))
        for y in range(H // 8):
            for x in range(L // 8):
                dx = (x * 8 / L - 0.5) * 2.0
                dy = (y * 8 / H - 0.42) * 1.5
                m.putpixel((x, y), int(255 * min(0.62, max(0.0, clair + 0.42 * (dx * dx + dy * dy) ** 0.8))))
        return Image.composite(nuit, i, m.resize((L, H), Image.BICUBIC))


def nord():
    m = Mur()
    m.etagere(40, 420, [112, 196, 280, 364])
    m.etagere(640, 990, [112, 196, 280, 364])
    # Le soupirail : un peu de vrai jour, et des herbes au ras du sol.
    m.r(452, 34, 610, 122, teinte(MUR, 0.6), None, 4)
    m.r(460, 42, 602, 114, (196, 226, 240))
    m.r(460, 88, 602, 114, (222, 238, 226))
    for k in range(22):
        x = 462 + k * 6.4
        m.p([(x, 114), (x + rng.uniform(-3, 9), 114 - rng.uniform(10, 34)), (x + 6, 114)], (104, 150, 92))
    for x in (505, 552):
        m.r(x, 42, x + 5, 114, (232, 232, 224))
    m.r(452, 114, 610, 122, (210, 208, 200))
    m.tuyau([(0, 18), (1024, 18)], (186, 120, 84), 11)
    return m.fini(0.02)


def est():
    m = Mur()
    # L'escalier de la cave, et la porte entrouverte en haut.
    m.r(792, 0, 930, 176, (74, 72, 96))
    m.r(800, 0, 900, 172, (250, 226, 160))
    m.p([(860, 0), (922, 0), (922, 190), (860, 172)], (170, 120, 86))
    m.o(874, 92, 4, 4, (236, 200, 96))
    for k in range(13):
        x, y = 800 - k * 46, 172 + k * 27
        m.r(x - 46, y, x + 14, H, teinte((128, 104, 104), 1.0 - k * 0.03))
        m.r(x - 50, y, x + 14, y + 8, BOIS)
    m.t([(900, 90), (240, 478)], BOIS_S, 9)
    m.t([(900, 88), (240, 476)], BOIS, 5)
    for k in range(3):  # De vieux cartons, en haut d'un placard.
        x = 70 + k * 96
        m.r(x, 120 - k % 2 * 26, x + 84, 196, (190, 146, 100), (130, 92, 66))
        m.r(x + 34, 120 - k % 2 * 26, x + 50, 196, (214, 184, 134))
    m.r(44, 196, 390, H, teinte(BOIS_S, 0.95), (80, 56, 52))
    for x in (60, 224):
        m.r(x, 212, x + 150, 500, BOIS, BOIS_S, 3)
        m.o(x + (138 if x == 60 else 12), 350, 5, 5, METAL)
    m.tuyau([(0, 40), (560, 40), (560, 0)], METAL, 13)
    return m.fini(0.06)


def sud():
    m = Mur()
    # Le panneau à outils : chaque silhouette à sa place.
    m.r(170, 60, 850, 330, (196, 158, 112), BOIS_S, 4)
    for x in range(186, 846, 14):
        for y in range(74, 326, 14):
            m.o(x, y, 1.4, 1.4, (150, 112, 82))
    for k in range(4):  # Des clés, de la plus grande à la plus petite.
        x, h = 216 + k * 36, 150 - k * 22
        m.r(x - 5, 100, x + 5, 100 + h, METAL, teinte(METAL, 0.6), 3)
        m.o(x, 98, 13, 13, METAL, teinte(METAL, 0.6))
        m.r(x - 5, 80, x + 5, 98, (196, 158, 112))
    m.r(392, 90, 404, 262, (206, 150, 92), BOIS_S, 3)  # Un marteau.
    m.r(366, 82, 430, 110, teinte(METAL, 0.8), ENCRE, 4)
    m.p([(470, 120), (640, 96), (640, 156), (470, 140)], METAL)  # Une scie.
    m.r(636, 84, 690, 168, (204, 92, 78), ENCRE, 8)
    m.r(650, 104, 676, 148, (196, 158, 112), None, 6)
    for k, c in enumerate([(224, 168, 78), (92, 128, 176), (204, 92, 78)]):  # Des tournevis.
        x = 500 + k * 44
        m.r(x - 8, 196, x + 8, 240, c, teinte(c, 0.6), 5)
        m.r(x - 2.5, 240, x + 2.5, 304, METAL)
    m.o(764, 220, 52, 52, (224, 168, 78), teinte((224, 168, 78), 0.6))  # Une rallonge enroulée.
    m.o(764, 220, 30, 30, (196, 158, 112), teinte((224, 168, 78), 0.6))
    m.r(90, 392, 940, 420, BOIS, BOIS_S)
    m.r(110, 420, 150, H, BOIS_S)
    m.r(880, 420, 920, H, BOIS_S)
    m.tuyau([(0, 22), (900, 22), (900, 512)], (186, 120, 84), 12)
    return m.fini(0.05)


def ouest():
    m = Mur()
    m.r(90, 90, 330, H, (206, 206, 200), (120, 124, 136), 26)  # Le chauffe-eau.
    m.r(90, 200, 330, 212, (150, 154, 164))
    m.o(210, 300, 30, 30, (240, 238, 226), ENCRE)
    m.t([(210, 300), (226, 282)], (204, 92, 78), 4)
    m.tuyau([(150, 92), (150, 30), (1024, 30)], (186, 120, 84), 14)
    m.tuyau([(270, 92), (270, 58), (700, 58), (700, 0)], METAL, 14)
    m.r(420, 250, 640, H, (222, 224, 226), (120, 124, 136), 10)  # La machine à laver.
    m.o(530, 380, 72, 72, (150, 158, 172), ENCRE)
    m.o(530, 380, 54, 54, (92, 128, 176))
    m.r(436, 262, 624, 292, (190, 196, 204))
    m.t([(690, 96), (850, 118), (1010, 92)], (232, 226, 206), 3)  # Du linge qui sèche.
    for x, c in [(716, (204, 92, 78)), (790, (224, 168, 78)), (868, (96, 152, 142)), (940, (132, 118, 176))]:
        m.p([(x, 100), (x + 52, 106), (x + 48, 200), (x + 4, 194)], c)
    return m.fini(0.05)


def plafond():
    i = Image.new("RGB", (512, 512), (86, 76, 88))
    d = ImageDraw.Draw(i)
    for k in range(9):  # Des solives.
        x = k * 60 + 4
        d.rectangle([x, 0, x + 26, 512], fill=teinte((142, 104, 84), rng.uniform(0.92, 1.05)))
        d.rectangle([x + 26, 0, x + 34, 512], fill=(62, 54, 72))
    d.rectangle([0, 372, 512, 392], fill=(150, 156, 168))
    d.rectangle([0, 392, 512, 400], fill=(72, 66, 84))
    return i.filter(ImageFilter.GaussianBlur(2))


def bois(l, h):
    i = Image.new("RGB", (l * S, h * S))
    d = ImageDraw.Draw(i)
    y = 0
    while y < h:
        c = teinte((176, 122, 84), rng.uniform(0.9, 1.08))
        d.rectangle([0, y * S, l * S, (y + 64) * S], fill=c)
        for k in range(16):
            yy = y + rng.uniform(4, 60)
            x = rng.uniform(-100, l)
            lg = rng.uniform(80, 420)
            pts = [((x + lg * t / 12) * S, (yy + 2.2 * ((t * 7919 + k) % 3 - 1) * 0.5) * S) for t in range(13)]
            d.line(pts, fill=teinte(c, rng.choice([0.86, 0.9, 1.08])), width=rng.choice([2, 3, 4]))
        d.rectangle([0, y * S, l * S, (y + 1.6) * S], fill=(104, 68, 58))
        y += 64
    return i.resize((l, h), Image.LANCZOS)


def impression(texte, l, h, dessin=None):
    """Imprimé à l'encre rouge sur le carton : seul l'alpha compte pour la forme."""
    i = Image.new("RGBA", (l * S, h * S), (150, 58, 48, 0))
    d = ImageDraw.Draw(i)
    c = (150, 58, 48, 255)
    if texte:
        t = 10
        police = ImageFont.truetype(str(ICI / "polices/LilitaOne.ttf"), t)
        while True:
            suivante = ImageFont.truetype(str(ICI / "polices/LilitaOne.ttf"), t + 4)
            b = d.textbbox((0, 0), texte, font=suivante)
            if b[2] - b[0] > (l - 34) * S or b[3] - b[1] > (h - 36) * S:
                break
            police, t = suivante, t + 4
        d.rounded_rectangle([5 * S, 5 * S, (l - 5) * S, (h - 5) * S], 12 * S, outline=c, width=5 * S)
        d.text((l * S / 2, h * S / 2), texte, font=police, fill=c, anchor="mm")
    if dessin == "haut":
        for x in (52, 148):
            d.polygon([(p * S, q * S) for p, q in [(x, 14), (x + 42, 76), (x + 17, 76), (x + 17, 160), (x - 17, 160), (x - 17, 76), (x - 42, 76)]], fill=c)
        d.rectangle([12 * S, 172 * S, 188 * S, 184 * S], fill=c)
    if dessin == "verre":
        d.pieslice([44 * S, -50 * S, 156 * S, 104 * S], 0, 180, fill=c)
        d.rectangle([94 * S, 96 * S, 106 * S, 164 * S], fill=c)
        d.rounded_rectangle([62 * S, 164 * S, 138 * S, 178 * S], 6 * S, fill=c)
        d.line([(p * S, q * S) for p, q in [(104, 28), (92, 50), (108, 62), (98, 84)]], fill=(0, 0, 0, 0), width=6 * S)
    return i.resize((l, h), Image.LANCZOS)


def main():
    p = Image.new("RGBA", (2048, 2048), (150, 58, 48, 0))
    for k, mur in enumerate([nord(), est(), sud(), ouest()]):
        p.paste(mur, (k % 2 * L, k // 2 * H))
    p.paste(plafond(), (0, 1024))
    p.paste(bois(1024, 512), (512, 1024))
    p.paste(impression("FRAGILE", 512, 200), (0, 1600))
    p.paste(impression("NE PAS SECOUER", 760, 200), (520, 1600))
    p.paste(impression("", 200, 200, "haut"), (1290, 1600))
    p.paste(impression("", 200, 200, "verre"), (1500, 1600))
    ou = ICI / "images/carton/planche.png"
    ou.parent.mkdir(exist_ok=True)
    p.save(ou, optimize=True)
    print(ou, ou.stat().st_size // 1024, "ko")


main()
