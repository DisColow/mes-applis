"""Fabrique une vidéo d'essai : un livre ouvert filmé à la main, dont on tourne les pages.
Usage : video_essai.py livre.txt sortie.mp4 [première page]   (demande opencv-python, pillow, numpy et ffmpeg)"""
import sys, subprocess, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
import glob
SERIF = [p for p in glob.glob("/usr/share/fonts/**/*.ttf", recursive=True) if any(k in p for k in ("LiberationSerif-Regular", "DejaVuSerif.ttf", "Tinos-Regular"))][0]
rng = np.random.default_rng(4)
PW, PH, FS = 900, 1300, 34
font = ImageFont.truetype(SERIF, FS); big = ImageFont.truetype(SERIF, 46)

def compose(text):
    """Met le texte en pages : lignes justifiées, alinéas, césures."""
    lines, W = [], PW - 170
    for p in text.strip().split("\n\n"):
        title = len(p) < 40 and not p.startswith("—") and p[-1] not in ".?!"
        if title: lines += [(p, 0, "titre"), ("", 0, "")]; continue
        cur, first = "", True
        words = p.split(" "); i = 0
        while i < len(words):
            w = words[i]; room = W - (45 if first else 0)
            if font.getlength((cur + " " + w).strip()) <= room: cur = (cur + " " + w).strip(); i += 1; continue
            k = len(w) // 2
            if len(w) > 7 and w.isalpha() and font.getlength(cur + " " + w[:k] + "-") <= room:
                cur += " " + w[:k] + "-"; words[i] = w[k:]
            lines.append((cur, 45 if first else 0, "plein")); cur, first = "", False
        lines.append((cur, 45 if first else 0, "fin"))
    return lines

def page(lines, n, right):
    im = Image.new("L", (PW, PH), 238); d = ImageDraw.Draw(im); x0 = 95 if right else 75; W = PW - 170; y = 100
    for t, ind, kind in lines:
        if kind == "titre": d.text((PW / 2, y + 10), t, 30, font=big, anchor="ma")
        elif kind == "plein" and " " in t:
            ws = t.split(" "); gap = (W - ind - sum(font.getlength(w) for w in ws)) / (len(ws) - 1); x = x0 + ind
            for w in ws: d.text((x, y), w, 35, font=font); x += font.getlength(w) + gap
        else: d.text((x0 + ind, y), t, 35, font=font)
        y += 50
    d.text((PW / 2, PH - 80), str(n), 60, font=font, anchor="ma")
    a = np.array(im, np.float32)
    # Ombre vers la reliure.
    g = np.linspace(0, 1, PW); g = 1 - 0.35 * np.exp(-(g if right else 1 - g) * 14)
    return a * g

def main():
    first = int(sys.argv[3]) if len(sys.argv) > 3 else 12
    lines = compose(open(sys.argv[1], encoding="utf-8").read()); per = 22
    pages = [page(lines[i:i + per], first + k, k % 2 == 1) for k, i in enumerate(range(0, len(lines), per))]
    if len(pages) % 2: pages.append(page([], first + len(pages), True))
    W, H, FPS = 1920, 1080, 30
    out = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "gray", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
                            "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "veryfast", "-crf", "24", sys.argv[2]], stdin=subprocess.PIPE)
    table = cv2.GaussianBlur(rng.normal(95, 25, (H, W)).astype(np.float32), (0, 0), 9)
    t = 0; prev = None
    def emit(left, right, lift=0.0, back=None):
        """Une image. lift : avancement de la feuille qui se tourne (de droite à gauche)."""
        nonlocal t, prev
        s = np.concatenate([left, right], 1).copy()
        if lift:
            w = int(PW * abs(np.cos(np.pi * lift)))
            if w > 4:
                leaf = cv2.resize(right_old if lift < 0.5 else back, (w, PH)) * (0.75 + 0.25 * abs(np.cos(np.pi * lift)))
                if lift < 0.5: s[:, PW:PW + w] = leaf
                else: s[:, PW - w:PW] = leaf
        h, w = s.shape
        # Tremblement de la main, légère perspective et rotation.
        jx, jy = 14 * np.sin(t / 17) + 5 * np.sin(t / 5), 9 * np.cos(t / 21) + 4 * np.sin(t / 6.3); r = 1.6 * np.sin(t / 60) + 1.5
        z = 0.76 + 0.012 * np.sin(t / 40)
        src = np.float32([[0, 0], [w, 0], [w, h], [0, h]])
        dst = np.float32([[-w / 2 * 0.965, -h / 2], [w / 2 * 0.965, -h / 2], [w / 2, h / 2], [-w / 2, h / 2]]) * z
        a = np.radians(r); R = np.float32([[np.cos(a), -np.sin(a)], [np.sin(a), np.cos(a)]])
        dst = (dst @ R.T + [W / 2 + jx, H / 2 + jy]).astype(np.float32)
        M = cv2.getPerspectiveTransform(src, dst)
        f = cv2.warpPerspective(s, M, (W, H), flags=cv2.INTER_AREA, borderValue=-1)
        f = np.where(f < 0, table, f)
        if lift: f = cv2.GaussianBlur(f, (15, 1), 0)
        else: f = cv2.GaussianBlur(f, (0, 0), 0.7 + 0.5 * abs(np.sin(t / 11)))
        f = f * (0.9 + 0.06 * np.sin(t / 90)) + rng.normal(0, 3, f.shape)
        out.stdin.write(np.clip(f, 0, 255).astype(np.uint8).tobytes()); t += 1
    for i in range(0, len(pages), 2):
        l, r = pages[i], pages[i + 1]
        for _ in range(int(FPS * 1.8)): emit(l, r)
        if i + 2 < len(pages):
            right_old = r
            globals()["right_old"] = r
            for k in range(1, 18): emit(l, pages[i + 3], k / 18, pages[i + 2])
    out.stdin.close(); out.wait(); print(len(pages), "pages,", t / FPS, "s")
main()
