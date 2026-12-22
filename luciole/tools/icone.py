"""Dessine l'icône de Luciole (assets/luciole.ico et .png). Usage : python tools/icone.py"""
import struct
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

T = 1024
im = Image.new("RGBA", (T, T))
d = ImageDraw.Draw(im)
d.rounded_rectangle((32, 32, T - 32, T - 32), 220, fill=(24, 27, 38, 255))
halo = Image.new("RGBA", (T, T), (255, 205, 80, 0))
ImageDraw.Draw(halo).ellipse((212, 212, T - 212, T - 212), fill=(255, 205, 80, 170))
im = Image.alpha_composite(im, halo.filter(ImageFilter.GaussianBlur(70)))
d = ImageDraw.Draw(im)
r = (272, 272, T - 272, T - 272)
d.ellipse(r, fill=(44, 49, 68, 255))
d.pieslice(r, -90, 90, fill=(255, 211, 92, 255))
d.ellipse(r, outline=(255, 211, 92, 255), width=36)
out = Path(__file__).parent.parent / "assets"
im.resize((256, 256), Image.LANCZOS).save(out / "luciole.png")

# Fichier .ico écrit à la main : .NET lit mal les images PNG, et Pillow oublie le masque des BMP.
tailles, entete, donnees = (16, 20, 24, 32, 48, 64, 128), b"", b""
for t in tailles:
    pixels = im.resize((t, t), Image.LANCZOS).transpose(Image.FLIP_TOP_BOTTOM).tobytes("raw", "BGRA")
    masque = bytes((t + 31) // 32 * 4 * t)
    bmp = struct.pack("<IiiHHIIiiII", 40, t, t * 2, 1, 32, 0, len(pixels) + len(masque), 0, 0, 0, 0) + pixels + masque
    entete += struct.pack("<BBBBHHII", t, t, 0, 0, 1, 32, len(bmp), 6 + 16 * len(tailles) + len(donnees))
    donnees += bmp
(out / "luciole.ico").write_bytes(struct.pack("<HHH", 0, 1, len(tailles)) + entete + donnees)
