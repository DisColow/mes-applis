"""Dessine l'icône de Clap (un clap de cinéma) : assets/clap.ico et assets/clap.png.

    python tools/make_icon.py
"""

from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "assets"
AMBER, DARK, BODY = (245, 184, 61, 255), (27, 29, 34, 255), (42, 47, 58, 255)


def draw(size: int = 512) -> Image.Image:
    k = size / 512
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Corps de l'ardoise
    d.rounded_rectangle([40 * k, 200 * k, 472 * k, 470 * k], radius=36 * k, fill=BODY)
    # Bande fixe rayée
    band = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    bd = ImageDraw.Draw(band)
    bd.rounded_rectangle([40 * k, 200 * k, 472 * k, 268 * k], radius=14 * k, fill=AMBER)
    for i in range(-2, 9):
        x = 40 * k + i * 70 * k
        bd.polygon([(x, 268 * k), (x + 35 * k, 268 * k), (x + 70 * k, 200 * k), (x + 35 * k, 200 * k)], fill=DARK)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([40 * k, 200 * k, 472 * k, 268 * k], radius=14 * k, fill=255)
    img.paste(band, (0, 0), mask)
    # Claquette ouverte (inclinée)
    top = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    td = ImageDraw.Draw(top)
    td.rounded_rectangle([40 * k, 110 * k, 472 * k, 178 * k], radius=14 * k, fill=AMBER)
    for i in range(-2, 9):
        x = 40 * k + i * 70 * k
        td.polygon([(x, 178 * k), (x + 35 * k, 178 * k), (x + 70 * k, 110 * k), (x + 35 * k, 110 * k)], fill=DARK)
    m2 = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m2).rounded_rectangle([40 * k, 110 * k, 472 * k, 178 * k], radius=14 * k, fill=255)
    top2 = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    top2.paste(top, (0, 0), m2)
    top2 = top2.rotate(14, center=(52 * k, 190 * k), resample=Image.BICUBIC)
    img.alpha_composite(top2)
    # Triangle « lecture »
    d.polygon([(214 * k, 312 * k), (214 * k, 428 * k), (318 * k, 370 * k)], fill=AMBER)
    return img


def main() -> None:
    OUT.mkdir(exist_ok=True)
    img = draw(512)
    img.save(OUT / "clap.png")
    img.save(OUT / "clap.ico", sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    print("assets/clap.ico")


if __name__ == "__main__":
    main()
