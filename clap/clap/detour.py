"""Retrait du fond d'une vidéo ou d'une photo (pour les superpositions).

Deux façons :
- « couleur » : un fond uni (fond vert, mur blanc…) devient transparent (filtre colorkey) ;
- « ia » : un petit réseau de neurones (U²-Net, 4,6 Mo) détoure le sujet principal, image par
  image. Le moteur (OpenCV) est le même que pour les visages, téléchargé à la première
  utilisation, et le modèle aussi.

Pour l'IA, Clap calcule un « masque » (vidéo en niveaux de gris : blanc = gardé) qui sert à
l'export. Pour l'aperçu, une copie légère déjà détourée est fabriquée (WebM avec transparence,
que le lecteur d'Edge sait afficher ; PNG transparent pour une photo).
"""

from __future__ import annotations

import hashlib
import queue
import subprocess
import threading
from pathlib import Path

from . import faces, media as media_mod, tools

MODEL_URL = "https://github.com/danielgatis/rembg/releases/download/v0.0.0/u2netp.onnx"
MASK_FPS = 15          # le masque est calculé 15 fois par seconde (puis suivi image par image)
MASK_MAX = 512         # taille maximale du masque (il est agrandi à l'export, bords adoucis)
PREVIEW_MAX = 640      # largeur maximale de la copie d'aperçu


class DetourError(Exception):
    pass


def model_path() -> Path:
    return faces.engine_dir() / "detourage-u2netp.onnx"


def mask_path(info: dict) -> Path:
    ext = "png" if info["kind"] == "image" else "mkv"
    return media_mod.cache_dir() / f"{info['id']}.masque.{ext}"


def color_params(bg: dict) -> tuple[str, float, float]:
    color = str(bg.get("color") or "#00ff00")
    if not (len(color) == 7 and color.startswith("#")):
        color = "#00ff00"
    return color, float(bg.get("sim", 0.25)), float(bg.get("blend", 0.08))


def key_of(bg: dict | None) -> str:
    """Nom court d'un réglage de fond (pour le fichier d'aperçu)."""
    mode = (bg or {}).get("mode", "aucun")
    if mode == "ia":
        return "ia"
    if mode == "couleur":
        c, s, b = color_params(bg)
        return "c" + hashlib.sha1(f"{c}{s:.3f}{b:.3f}".encode()).hexdigest()[:10]
    return ""


def preview_path(info: dict, key: str) -> Path:
    ext = "png" if info["kind"] == "image" else "webm"
    return media_mod.cache_dir() / f"{info['id']}.detour-{key}.{ext}"


def colorkey_filter(bg: dict) -> str:
    c, s, b = color_params(bg)
    return f"colorkey=0x{c[1:]}:{max(0.01, min(1.0, s)):.3f}:{max(0.0, min(1.0, b)):.3f}"


# --- masque par IA -------------------------------------------------------------------------------
def _net(progress, cancelled, w: int, h: int):
    """Fonction qui calcule le masque (octets gris, blanc = sujet) d'une image BGR brute w×h."""
    cv2 = faces.install(lambda f, t: progress(0.9 * f, t), cancelled)
    if not model_path().is_file():
        faces._download(MODEL_URL, model_path(), lambda f, t: progress(0.9 + 0.1 * f, t),
                        "Téléchargement du modèle de détourage", cancelled)
    if tools.ANDROID:
        from . import android
        return android.segmenter(str(model_path()), w, h)
    import numpy as np
    net = cv2.dnn.readNetFromONNX(str(model_path()))
    return lambda buf: _predict(cv2, np, net, np.frombuffer(buf, np.uint8).reshape(h, w, 3)).tobytes()


def _predict(cv2, np, net, img):
    """Masque 0-255 (blanc = sujet) pour une image BGR."""
    blob = cv2.dnn.blobFromImage(img, 1 / 255.0, (320, 320), swapRB=True).astype(np.float32)
    mean = np.array([0.485, 0.456, 0.406], np.float32).reshape(1, 3, 1, 1)
    std = np.array([0.229, 0.224, 0.225], np.float32).reshape(1, 3, 1, 1)
    net.setInput((blob - mean) / std)
    p = net.forward()[0, 0]
    p = (p - p.min()) / (p.max() - p.min() + 1e-8)
    return cv2.resize((p * 255).astype(np.uint8), (img.shape[1], img.shape[0]), interpolation=cv2.INTER_LINEAR)


def mask_size(info: dict) -> tuple[int, int]:
    w, h = int(info.get("width") or 640), int(info.get("height") or 360)
    k = min(1.0, MASK_MAX / max(w, h))
    return max(2, int(round(w * k / 2)) * 2), max(2, int(round(h * k / 2)) * 2)


def make_mask(info: dict, progress, cancelled=lambda: False) -> Path:
    out = mask_path(info)
    if out.exists():
        return out
    mw, mh = mask_size(info)
    predict = _net(lambda f, t: progress("download", f, t), cancelled, mw, mh)
    still = info["kind"] == "image"
    args = [tools.ffmpeg(), "-v", "error", "-nostdin", "-i", info["path"]]
    args += ["-frames:v", "1"] if still else ["-an", "-r", str(MASK_FPS)]
    args += ["-vf", f"scale={mw}:{mh}", "-f", "rawvideo", "-pix_fmt", "bgr24", "-"]
    src = tools.popen(args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    tmp = out.with_name(out.stem + ".part" + out.suffix)
    enc_args = [tools.ffmpeg(), "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "gray",
                "-s", f"{mw}x{mh}", "-r", str(MASK_FPS), "-i", "-"]
    enc_args += ["-frames:v", "1", str(tmp)] if still else ["-c:v", "ffv1", "-pix_fmt", "gray", str(tmp)]
    enc = tools.popen(enc_args, stdin_pipe=True, stderr=subprocess.DEVNULL)
    size, n = mw * mh * 3, 0
    total = 1 if still else max(1, int(float(info.get("duration") or 1) * MASK_FPS))
    try:
        while True:
            if cancelled():
                raise DetourError("Annulé.")
            buf = src.stdout.read(size)
            if len(buf) < size:
                break
            enc.stdin.write(predict(buf))
            n += 1
            if n % 3 == 0 or still:
                progress("mask", min(0.99, n / total), f"Détourage… {min(99, int(100 * n / total))} %")
    finally:
        src.stdout.close()
        src.kill() if cancelled() else src.wait()
        try:
            enc.stdin.close()
        except OSError:
            pass
        enc.wait()
    if cancelled() or not n or not tmp.exists():
        tmp.unlink(missing_ok=True)
        raise DetourError("Annulé." if cancelled() else "Détourage impossible.")
    tmp.replace(out)
    return out


# --- copie d'aperçu détourée -----------------------------------------------------------------------
def preview_size(info: dict) -> tuple[int, int]:
    w, h = int(info.get("width") or 640), int(info.get("height") or 360)
    pw = min(PREVIEW_MAX, w)
    return max(2, int(round(pw / 2)) * 2), max(2, int(round(h * pw / w / 2)) * 2)


def make_preview(info: dict, bg: dict, progress, cancelled=lambda: False) -> Path:
    key = key_of(bg)
    out = preview_path(info, key)
    if out.exists():
        return out
    pw, ph = preview_size(info)
    still = info["kind"] == "image"
    if bg.get("mode") == "ia":
        mask = make_mask(info, progress, cancelled)
        fps = float(info.get("fps") or 30) or 30
        args = [tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"]]
        args += ["-loop", "1"] if still else []
        args += ["-i", str(mask), "-filter_complex",
                 f"[0:v]scale={pw}:{ph},format=yuva420p[s];"
                 f"[1:v]{'' if still else f'fps={fps:g},'}scale={pw}:{ph},format=gray[m];[s][m]alphamerge[v]",
                 "-map", "[v]"]
    else:
        args = [tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"],
                "-vf", f"scale={pw}:{ph},format=rgba,{colorkey_filter(bg)},format=yuva420p"]
    progress("preview", 0.5, "Préparation de l'aperçu transparent…")
    tmp = out.with_name(out.stem + ".part" + out.suffix)
    if still:
        args += ["-frames:v", "1", "-pix_fmt", "rgba", str(tmp)]
    else:
        args += (["-map", "0:a:0?"] if bg.get("mode") == "ia" else []) + [
            "-c:v", "libvpx-vp9", "-pix_fmt", "yuva420p", "-b:v", "0", "-crf", "36", "-deadline", "realtime",
            "-cpu-used", "8", "-row-mt", "1", "-auto-alt-ref", "0", "-c:a", "libopus", "-b:a", "96k", str(tmp)]
    r = tools.run(args, timeout=None)
    if r.returncode != 0 or not tmp.exists():
        tmp.unlink(missing_ok=True)
        raise DetourError("Aperçu transparent impossible : " + r.stderr.decode("utf-8", "replace")[-200:])
    tmp.replace(out)
    return out


def pick_color(info: dict) -> str:
    """Couleur du fond, devinée sur les bords de la première image (fond vert, mur…)."""
    r = tools.run([tools.ffmpeg(), "-v", "error", "-i", info["path"], "-frames:v", "1",
                   "-vf", "scale=64:36", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], timeout=30)
    px = r.stdout
    if len(px) < 64 * 36 * 3:
        return "#00ff00"
    pts = [(x, y) for x in range(64) for y in (0, 1, 34, 35)] + [(x, y) for y in range(36) for x in (0, 1, 62, 63)]
    acc = [0, 0, 0]
    for x, y in pts:
        i = (y * 64 + x) * 3
        for c in range(3):
            acc[c] += px[i + c]
    return "#" + "".join(f"{int(a / len(pts)):02x}" for a in acc)


class Detourer:
    """File d'attente : prépare les aperçus détourés l'un après l'autre, en arrière-plan."""

    def __init__(self, notify):
        self._notify = notify
        self._q: queue.Queue = queue.Queue()
        self._pending: set = set()
        self._cancel = False
        threading.Thread(target=self._loop, daemon=True).start()

    def request(self, info: dict, bg: dict) -> bool:
        """True si l'aperçu est déjà prêt ; sinon il est mis en préparation."""
        key = key_of(bg)
        if not key or preview_path(info, key).exists():
            return True
        if (info["id"], key) not in self._pending:
            self._pending.add((info["id"], key))
            self._q.put((dict(info), dict(bg)))
        return False

    def cancel(self) -> None:
        self._cancel = True

    def _loop(self):
        while True:
            info, bg = self._q.get()
            key = key_of(bg)
            self._cancel = False
            say = lambda step, f, t: self._notify("detour", {"state": "progress", "media": info["id"], "key": key,  # noqa: E731
                                                              "step": step, "progress": f, "text": t})
            try:
                make_preview(info, bg, say, lambda: self._cancel)
                self._notify("detour", {"state": "done", "media": info["id"], "key": key})
            except Exception as e:  # noqa: BLE001
                self._notify("detour", {"state": "error", "media": info["id"], "key": key, "message": str(e)})
            finally:
                self._pending.discard((info["id"], key))
