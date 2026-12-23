"""Vidéo d'essai difficile : livre de poche filmé à la main, pages bombées, petite police, flou, lumière inégale, compression.
Usage : video_dure.py livre.txt sortie.mp4 [première page] [flou=1.2] [largeur=1920]   (opencv-python, pillow, numpy, ffmpeg)"""
import sys, subprocess, glob, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
SERIF = [p for p in glob.glob("/usr/share/fonts/**/*.ttf", recursive=True) if "LiberationSerif-Regular" in p][0]
first = int(sys.argv[3]) if len(sys.argv) > 3 else 12
flou = float(sys.argv[4]) if len(sys.argv) > 4 else 1.2
W = int(sys.argv[5]) if len(sys.argv) > 5 else 1920
K = W / 1920; H = int(1080 * K); FPS = 30
rng = np.random.default_rng(7)
R = 2  # finesse du papier : pages dessinées en grand puis réduites, comme par un objectif
PW, PH, FS, LH, PER = 900 * R, 1450 * R, 31 * R, 42 * R, 30
font = ImageFont.truetype(SERIF, FS); big = ImageFont.truetype(SERIF, 40 * R); TW = PW - 150 * R

def compose(text):
    lines = []
    for p in text.strip().split("\n\n"):
        if len(p) < 40 and not p.startswith("—") and p[-1] not in ".?!»": lines += [(p, 0, "titre"), ("", 0, "")]; continue
        cur, first_, ws, i = "", True, p.replace("'", "’").split(" "), 0
        while i < len(ws):
            w = ws[i]; room = TW - (40 * R if first_ else 0)
            if font.getlength((cur + " " + w).strip()) <= room: cur = (cur + " " + w).strip(); i += 1; continue
            k = len(w) // 2
            if len(w) > 7 and w.isalpha() and font.getlength(cur + " " + w[:k] + "-") <= room: cur += " " + w[:k] + "-"; ws[i] = w[k:]
            lines.append((cur, 40 * R if first_ else 0, "plein")); cur, first_ = "", False
        lines.append((cur, 40 * R if first_ else 0, "fin"))
    return lines

def page(lines, n, right):
    im = Image.new("L", (PW, PH), 226); d = ImageDraw.Draw(im); x0 = (85 if right else 65) * R; y = 80 * R
    for t, ind, kind in lines:
        if kind == "titre": d.text((PW / 2, y), t, 45, font=big, anchor="ma")
        elif kind == "plein" and " " in t:
            ws = t.split(" "); gap = (TW - ind - sum(font.getlength(w) for w in ws)) / (len(ws) - 1); x = x0 + ind
            for w in ws: d.text((x, y), w, 48, font=font); x += font.getlength(w) + gap
        else: d.text((x0 + ind, y), t, 48, font=font)
        y += LH
    if n: d.text((PW / 2, PH - 70 * R), str(n), 70, font=font, anchor="ma")
    a = np.array(im, np.float32)
    # Page bombée : les lignes plongent vers la reliure et s'y tassent ; le bord extérieur retombe un peu.
    x = np.arange(PW, dtype=np.float32) / PW; d = x if right else 1 - x
    drop = (55 * np.exp(-d / 0.13) + 16 * d ** 3) * R
    squeeze = d + 0.035 * np.exp(-d / 0.09) - 0.035 * np.exp(-1 / 0.09)
    sx = (squeeze if right else 1 - squeeze) * PW
    mx = np.repeat(sx[None].astype(np.float32), PH, 0); my = np.arange(PH, dtype=np.float32)[:, None] - drop[None]
    a = cv2.remap(a, mx, my.astype(np.float32), cv2.INTER_LINEAR, borderValue=200)
    return a * (1 - 0.5 * np.exp(-d * 11) - 0.12 * d)

lines = compose(open(sys.argv[1], encoding="utf-8").read())
pages = [page(lines[i:i + PER], first + k, k % 2 == 1) for k, i in enumerate(range(0, len(lines), PER))]
if len(pages) % 2: pages.append(page([], 0, True))
out = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "gray", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "veryfast", "-b:v", f"{int(9 * K * K ** .5)}M", "-maxrate", f"{int(12 * K * K)}M", "-bufsize", "24M", sys.argv[2]], stdin=subprocess.PIPE)
table = cv2.resize(cv2.GaussianBlur(rng.normal(95, 25, (270, 480)).astype(np.float32), (0, 0), 3), (W, H))
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); light = 0.72 + 0.33 * np.exp(-((xx / W - 0.3) ** 2 + (yy / H - 0.35) ** 2) / 0.3)
noise = [rng.normal(0, 4.5, (H, W)).astype(np.float32) for _ in range(5)]
t = 0
def emit(s, blurx=0):
    global t
    h, w = s.shape
    z = (0.70 + 0.01 * np.sin(t / 40)) * K / R
    src = np.float32([[0, 0], [w, 0], [w, h], [0, h]])
    dst = np.float32([[-w / 2 * 0.93, -h / 2], [w / 2 * 0.93, -h / 2], [w / 2, h / 2], [-w / 2, h / 2]]) * z
    a = np.radians(1.8 * np.sin(t / 60) + 1.3); rot = np.float32([[np.cos(a), -np.sin(a)], [np.sin(a), np.cos(a)]])
    c = [W / 2 + K * (14 * np.sin(t / 17) + 5 * np.sin(t / 5)), H / 2 + K * (9 * np.cos(t / 21) + 4 * np.sin(t / 6.3))]
    M = cv2.getPerspectiveTransform(src, (dst @ rot.T + c).astype(np.float32))
    f = cv2.warpPerspective(s, M, (W, H), flags=cv2.INTER_AREA, borderValue=-1); f = np.where(f < 0, table, f)
    f = cv2.GaussianBlur(f, (0, 0), (flou + 0.35 * abs(np.sin(t / 11))) * K ** 0.5)
    if blurx: f = cv2.blur(f, (int(blurx * K) | 1, 1))
    out.stdin.write(np.clip(f * light + noise[t % 5], 0, 255).astype(np.uint8).tobytes()); t += 1
cv2.setNumThreads(4)
for i in range(0, len(pages), 2):
    s = np.concatenate(pages[i:i + 2], 1)
    s = cv2.GaussianBlur(s, (0, 0), 0.6 * R / 2)
    for _ in range(int(FPS * 2)): emit(s)
    if i + 2 < len(pages):
        n = np.concatenate(pages[i + 2:i + 4], 1)
        for k in range(1, 15):
            m = s.copy(); c = int(2 * PW * (1 - k / 15)); m[:, c:] = n[:, c:]; emit(m, 25)
out.stdin.close(); out.wait(); print(len(pages), "pages", t / FPS, "s")
