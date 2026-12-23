"""Fabrique les PDF d'essai : un livre mis en page par LibreOffice (alinéas, césures, titre courant, numéros), et sa version scannée.
Usage : pdf_essai.py livre.txt sortie.pdf titre première_page [scan]   (demande libreoffice ; pour « scan » : poppler, pillow, numpy)"""
import sys, subprocess, tempfile, os, glob
from xml.sax.saxutils import escape

def fodt(text, title, first):
    body = ""
    # Coupures possibles au milieu des longs mots, comme chez un imprimeur.
    soft = lambda p: " ".join(w[:len(w) // 2] + "\u00ad" + w[len(w) // 2:] if len(w) > 7 and w.isalpha() else w for w in p.split(" "))
    for p in text.strip().split("\n\n"):
        p = " ".join(p.split())
        kind = "T" if len(p) < 70 and not p.startswith(("—", "«")) and p[-1] not in ".?!:…»" else "P"
        body += f'<text:p text:style-name="{kind}{"" if body else "1"}">{escape(soft(p))}</text:p>\n'
    font = 'fo:font-size="11pt" style:font-name="F" fo:language="fr" fo:country="FR"'
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<office:document xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0" xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0" xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0" xmlns:svg="urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0" office:version="1.2" office:mimetype="application/vnd.oasis.opendocument.text">
<office:font-face-decls><style:font-face style:name="F" svg:font-family="'Liberation Serif'"/></office:font-face-decls>
<office:styles>
<style:style style:name="P" style:family="paragraph"><style:paragraph-properties fo:text-align="justify" fo:text-indent="0.6cm" fo:line-height="125%" fo:hyphenation-ladder-count="no-limit"/><style:text-properties {font} fo:hyphenate="true" fo:hyphenation-remain-char-count="2" fo:hyphenation-push-char-count="2"/></style:style>
<style:style style:name="T" style:family="paragraph"><style:paragraph-properties fo:text-align="center" fo:margin-top="0.8cm" fo:margin-bottom="0.5cm" fo:keep-with-next="always"/><style:text-properties {font.replace("11pt", "13pt")}/></style:style>
<style:style style:name="H" style:family="paragraph"><style:paragraph-properties fo:text-align="center" fo:margin-bottom="0.4cm"/><style:text-properties {font.replace("11pt", "9pt")}/></style:style>
<style:style style:name="N" style:family="paragraph"><style:paragraph-properties fo:text-align="center" fo:margin-top="0.4cm"/><style:text-properties {font.replace("11pt", "9pt")}/></style:style>
</office:styles>
<office:automatic-styles>{"".join(f'<style:style style:name="{k}1" style:family="paragraph" style:parent-style-name="{k}" style:master-page-name="Standard"><style:paragraph-properties style:page-number="{first}"/></style:style>' for k in "PT")}<style:page-layout style:name="L"><style:page-layout-properties fo:page-width="12cm" fo:page-height="19cm" fo:margin="1.5cm"/><style:header-style/><style:footer-style/></style:page-layout></office:automatic-styles>
<office:master-styles><style:master-page style:name="Standard" style:page-layout-name="L"><style:header><text:p text:style-name="H">{escape(title.upper())}</text:p></style:header><style:footer><text:p text:style-name="N"><text:page-number text:select-page="current"/></text:p></style:footer></style:master-page></office:master-styles>
<office:body><office:text>{body}</office:text></office:body></office:document>'''

def scan(pdf, tmp):
    """Double page photocopiée : deux pages par feuille, un peu de travers, grisée, sans aucun texte dans le PDF."""
    import numpy as np
    from PIL import Image, ImageFilter
    rng = np.random.default_rng(3)
    subprocess.run(["pdftoppm", "-r", "170", "-gray", pdf, tmp + "/p"], check=True)
    pages = [Image.open(f) for f in sorted(glob.glob(tmp + "/p*.pgm"))]
    if len(pages) % 2: pages.append(Image.new("L", pages[0].size, 255))
    out = []
    for i in range(0, len(pages), 2):
        w, h = pages[i].size
        s = Image.new("L", (2 * w, h), 255); s.paste(pages[i], (0, 0)); s.paste(pages[i + 1], (w, 0))
        s = s.rotate(float(rng.uniform(-1.2, 1.2)), resample=Image.BICUBIC, fillcolor=255).filter(ImageFilter.GaussianBlur(0.6))
        a = np.asarray(s, np.float32) * 0.8 + 35 + rng.normal(0, 7, (h, 2 * w))
        a -= 60 * np.exp(-np.abs(np.arange(2 * w) - w) / 25)
        out.append(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)))
    out[0].save(pdf, save_all=True, append_images=out[1:], resolution=170, quality=60)

def main():
    src, dst, title, first = sys.argv[1:5]
    with tempfile.TemporaryDirectory() as tmp:
        open(tmp + "/a.fodt", "w", encoding="utf-8").write(fodt(open(src, encoding="utf-8").read(), title, first))
        subprocess.run(["soffice", f"-env:UserInstallation=file://{tmp}/profil", "--headless", "--convert-to", "pdf", "--outdir", tmp, tmp + "/a.fodt"], check=True, stdout=subprocess.DEVNULL)
        os.replace(tmp + "/a.pdf", dst) if os.stat(tmp).st_dev == os.stat(os.path.dirname(os.path.abspath(dst))).st_dev else open(dst, "wb").write(open(tmp + "/a.pdf", "rb").read())
        if "scan" in sys.argv: scan(dst, tmp)
main()
