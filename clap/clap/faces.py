"""Détection et suivi des visages, pour les flouter (anonymisation).

Le moteur (OpenCV + le petit modèle YuNet) n'est pas inclus dans Clap.exe pour qu'il reste
léger : il est téléchargé à la première utilisation dans %LOCALAPPDATA%\\Clap\\visages.
Tout se passe sur l'ordinateur.

La vidéo est lue 8 fois par seconde ; chaque image passe dans le détecteur ; les détections
proches d'une image à l'autre sont reliées en « pistes » (un visage = une personne qui bouge).
On garde les coordonnées en fractions de l'image (0 à 1) : le résultat ne dépend pas de la
taille de la vidéo.
"""

from __future__ import annotations

import base64
import importlib
import json
import os
import subprocess
import sys
import threading
import urllib.request
import zipfile
from pathlib import Path

from . import media as media_mod
from . import tools

SAMPLE_FPS = 8
MAX_GAP = 1.0        # un visage perdu moins d'une seconde reste la même piste (et reste flouté)
PAD = 0.3            # le flou commence un peu avant la 1re détection et finit un peu après
MODEL_URL = ("https://media.githubusercontent.com/media/opencv/opencv_zoo/main/models/"
             "face_detection_yunet/face_detection_yunet_2023mar.onnx")
PYPI = "https://pypi.org/pypi/{}/json"


class FaceError(Exception):
    pass


def engine_dir() -> Path:
    d = tools.data_dir() / "visages"
    d.mkdir(parents=True, exist_ok=True)
    return d


def _site() -> Path:
    return engine_dir() / f"py{sys.version_info.major}{sys.version_info.minor}"


def model_path() -> Path:
    return engine_dir() / "yunet.onnx"


def engine_ready() -> bool:
    if tools.ANDROID:  # OpenCV est inclus dans l'appli Android : seul le modèle se télécharge
        return model_path().is_file()
    try:
        _import_cv2(install=False)
    except FaceError:
        return False
    return model_path().is_file()


# --- installation du moteur ----------------------------------------------------------------------
def pick_wheel(files: list, kind: str, py: str) -> str | None:
    """Adresse du paquet Windows 64 bits qui convient (py = « 312 » pour Python 3.12)."""
    for f in files:
        name = f.get("filename", "")
        if not name.endswith("win_amd64.whl") or f.get("yanked"):
            continue
        if kind == "opencv" and ("abi3" in name or f"cp{py}-" in name):
            return f.get("url")
        if kind == "numpy" and f"cp{py}-cp{py}-" in name:
            return f.get("url")
    return None


def _wheel_url(package: str, kind: str) -> str:
    py = f"{sys.version_info.major}{sys.version_info.minor}"
    req = urllib.request.Request(PYPI.format(package), headers={"User-Agent": "Clap"})
    with urllib.request.urlopen(req, timeout=30) as r:
        data = json.loads(r.read().decode("utf-8"))
    url = pick_wheel(data.get("urls") or [], kind, py)
    if not url:
        raise FaceError(f"Pas de paquet {package} pour ce Windows.")
    return url


def _download(url: str, dest: Path, progress, label: str, cancelled) -> None:
    tmp = dest.with_name(dest.name + ".part")
    req = urllib.request.Request(url, headers={"User-Agent": "Clap"})
    try:
        r = urllib.request.urlopen(req, timeout=60)
    except Exception as e:  # noqa: BLE001
        raise FaceError(f"Téléchargement impossible ({e}) : {url}") from e
    with r, open(tmp, "wb") as out:
        total = int(r.headers.get("Content-Length") or 0)
        done = 0
        while not cancelled():
            buf = r.read(1024 * 1024)
            if not buf:
                break
            out.write(buf)
            done += len(buf)
            if total:
                progress(done / total, f"{label}… {done // 1_000_000} / {total // 1_000_000} Mo")
    if cancelled():
        tmp.unlink(missing_ok=True)
        raise FaceError("Annulé.")
    tmp.replace(dest)


_DLL_HANDLES: list = []


def _dll_dirs(site: Path) -> None:
    """Windows : dossiers où chercher les DLL d'OpenCV et de numpy (et celles fournies dans l'exe)."""
    if os.name != "nt" or not hasattr(os, "add_dll_directory"):
        return
    dirs = [getattr(sys, "_MEIPASS", None), os.path.dirname(sys.executable), str(site),
            str(site / "cv2"), str(site / "numpy.libs")]
    for d in dirs:
        if d and os.path.isdir(d):
            try:
                _DLL_HANDLES.append(os.add_dll_directory(d))
            except OSError:
                pass


def _import_cv2(install: bool, progress=lambda f, t: None, cancelled=lambda: False):
    try:
        import cv2  # noqa: F401 - déjà disponible (développement)
        return cv2
    except ImportError:
        pass
    site = _site()
    if (site / "cv2").is_dir():
        if str(site) not in sys.path:
            sys.path.insert(0, str(site))
        _dll_dirs(site)
        importlib.invalidate_caches()
        try:
            import cv2
            return cv2
        except ImportError as e:
            if not install:
                raise FaceError(f"OpenCV ne se charge pas ({e}).") from e
    if not install:
        raise FaceError("Le moteur de détection des visages n'est pas installé.")
    if os.name != "nt":
        raise FaceError("OpenCV introuvable : pip install opencv-python-headless")
    # Windows : les paquets officiels (numpy, OpenCV) sont simplement décompressés.
    tmp_site = site.with_name(site.name + ".tmp")
    if tmp_site.exists():
        import shutil
        shutil.rmtree(tmp_site, ignore_errors=True)
    tmp_site.mkdir(parents=True)
    parts = [("numpy", "numpy", 0.0, 0.25), ("opencv-python-headless", "opencv", 0.25, 0.95)]
    for package, kind, a, b in parts:
        whl = engine_dir() / f"{kind}.whl"
        _download(_wheel_url(package, kind), whl,
                  lambda f, t, a=a, b=b: progress(a + (b - a) * f, t),
                  "Téléchargement du moteur de détection des visages", cancelled)
        with zipfile.ZipFile(whl) as z:
            z.extractall(tmp_site)
        whl.unlink(missing_ok=True)
    if site.exists():
        import shutil
        shutil.rmtree(site, ignore_errors=True)
    tmp_site.replace(site)
    return _import_cv2(install=False)


def install(progress, cancelled=lambda: False):
    """Installe le moteur (OpenCV) et le modèle de visages. Renvoie cv2 (None sur Android)."""
    cv2 = None if tools.ANDROID else _import_cv2(True, lambda f, t: progress(0.95 * f, t), cancelled)
    if not model_path().is_file():
        _download(MODEL_URL, model_path(), lambda f, t: progress(0.95 + 0.05 * f, t),
                  "Téléchargement du modèle de visages", cancelled)
    return cv2


# --- suivi -----------------------------------------------------------------------------------------
def _iou(a, b) -> float:
    ax, ay, aw, ah = a
    bx, by, bw, bh = b
    ix = max(0.0, min(ax + aw, bx + bw) - max(ax, bx))
    iy = max(0.0, min(ay + ah, by + bh) - max(ay, by))
    inter = ix * iy
    union = aw * ah + bw * bh - inter
    return inter / union if union > 0 else 0.0


def _close(a, b) -> bool:
    """Même visage d'une image à l'autre : boîtes qui se recouvrent ou centres proches."""
    if _iou(a, b) > 0.15:
        return True
    acx, acy = a[0] + a[2] / 2, a[1] + a[3] / 2
    bcx, bcy = b[0] + b[2] / 2, b[1] + b[3] / 2
    size = max(a[2], a[3], b[2], b[3])
    return ((acx - bcx) ** 2 + (acy - bcy) ** 2) ** 0.5 < 0.8 * size


def link(frames: list[tuple[float, list]]) -> list[dict]:
    """Relie les détections [(t, [(x, y, w, h, score), …]), …] en pistes."""
    tracks: list[dict] = []
    for t, dets in frames:
        live = [tr for tr in tracks if t - tr["samples"][-1][0] <= MAX_GAP + 1e-6]
        used = set()
        for d in sorted(dets, key=lambda d: -d[4]):
            box = tuple(d[:4])
            best, best_score = None, 0.0
            for tr in live:
                if id(tr) in used:
                    continue
                last = tuple(tr["samples"][-1][1:5])
                if _close(last, box):
                    sc = _iou(last, box) + 0.01
                    if sc > best_score:
                        best, best_score = tr, sc
            if best is None:
                best = {"samples": [], "score": 0.0}
                tracks.append(best)
            used.add(id(best))
            best["samples"].append([round(t, 3), *[round(v, 4) for v in box]])
            best["score"] = max(best["score"], float(d[4]))
    # Une détection isolée et peu sûre est sans doute une erreur ; les autres sont gardées
    # (pour anonymiser, mieux vaut flouter un peu trop que pas assez).
    tracks = [tr for tr in tracks if len(tr["samples"]) >= 2 or tr["score"] >= 0.8]
    for i, tr in enumerate(tracks):
        tr["id"] = f"v{i + 1}"
    return tracks


def box_at(samples: list, t: float):
    """Boîte (x, y, w, h) d'une piste à l'instant t de la vidéo source, ou None."""
    if not samples or t < samples[0][0] - PAD or t > samples[-1][0] + PAD:
        return None
    if t <= samples[0][0]:
        return samples[0][1:5]
    for a, b in zip(samples, samples[1:]):
        if a[0] <= t <= b[0]:
            if b[0] - a[0] > MAX_GAP + 1e-6:
                # Trou : on garde la dernière position un moment, puis plus rien.
                if t - a[0] <= PAD:
                    return a[1:5]
                if b[0] - t <= PAD:
                    return b[1:5]
                return None
            k = (t - a[0]) / (b[0] - a[0]) if b[0] > a[0] else 0
            return [a[i] + (b[i] - a[i]) * k for i in range(1, 5)]
    return samples[-1][1:5]


# --- recadrage qui suit le visage -----------------------------------------------------------------
FOLLOW_STEP = 0.2     # un point du trajet toutes les 0,2 s
FOLLOW_SMOOTH = 0.8   # lissage : moyenne sur ± 0,8 s (une caméra calme, pas de saccades)


def follow_path(tracks: list, duration: float, still: bool = False) -> list:
    """Trajet du cadre [[t, cx, cy], …] (centre du visage principal, en fractions de l'image).

    Le visage principal est celui qui est le plus grand et le plus longtemps à l'écran ; quand
    il n'est pas là, on suit le plus grand visage présent, sinon on garde la dernière position.
    """
    if not tracks:
        return []
    weight = lambda tr: sum(s[3] * s[4] for s in tr["samples"])  # noqa: E731
    main = max(tracks, key=weight)
    times = [0.0] if still else [i * FOLLOW_STEP for i in range(int(max(duration, 0) / FOLLOW_STEP) + 2)]
    raw, last = [], None
    for t in times:
        b = box_at(main["samples"], t)
        if b is None:
            present = [(box_at(tr["samples"], t), tr) for tr in tracks]
            present = [(bb, tr) for bb, tr in present if bb is not None]
            if present:
                b = max(present, key=lambda p: p[0][2] * p[0][3])[0]
        if b is not None:
            last = (b[0] + b[2] / 2, b[1] + b[3] * 0.45)
        raw.append(last)
    first = next((r for r in raw if r is not None), (0.5, 0.5))
    pts, prev = [], first
    for r in raw:
        prev = r or prev
        pts.append(prev)
    k = max(1, int(FOLLOW_SMOOTH / FOLLOW_STEP))
    out = []
    for i, t in enumerate(times):
        win = pts[max(0, i - k): i + k + 1]
        out.append([round(t, 2), round(sum(p[0] for p in win) / len(win), 4), round(sum(p[1] for p in win) / len(win), 4)])
    return out


def follow_at(path: list, t: float):
    """Centre (cx, cy) du cadre à l'instant t de la source (interpolé)."""
    if not path:
        return 0.5, 0.5
    if t <= path[0][0]:
        return path[0][1], path[0][2]
    for a, b in zip(path, path[1:]):
        if a[0] <= t <= b[0]:
            k = (t - a[0]) / (b[0] - a[0]) if b[0] > a[0] else 0
            return a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k
    return path[-1][1], path[-1][2]


# --- analyse d'une vidéo --------------------------------------------------------------------------
def cache_path(mid: str) -> Path:
    return media_mod.cache_dir() / f"{mid}.visages.json"


def analyse(info: dict, progress, cancelled=lambda: False) -> dict:
    cached = cache_path(info["id"])
    if cached.exists():
        try:
            return json.loads(cached.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError):
            pass
    cv2 = install(lambda f, t: progress("download", f, t), cancelled)

    vw, vh = int(info.get("width") or 0), int(info.get("height") or 0)
    if not vw or not vh:
        raise FaceError("Ce n'est pas une vidéo.")
    tw = min(640, vw)
    th = max(2, int(round(vh * tw / vw / 2)) * 2)
    tw = max(2, int(round(tw / 2)) * 2)
    detect = detector(cv2, tw, th)
    still = info["kind"] == "image"
    args = [tools.ffmpeg(), "-v", "error", "-nostdin"]
    if still:
        args += ["-i", info["path"], "-frames:v", "1", "-vf", f"scale={tw}:{th}"]
    else:
        args += ["-i", info["path"], "-an", "-vf", f"fps={SAMPLE_FPS},scale={tw}:{th}"]
    args += ["-f", "rawvideo", "-pix_fmt", "bgr24", "-"]
    proc = tools.popen(args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    size = tw * th * 3
    frames = []
    total = max(1, int(info.get("duration", 0) * SAMPLE_FPS)) if not still else 1
    n = 0
    try:
        while True:
            if cancelled():
                raise FaceError("Annulé.")
            buf = proc.stdout.read(size)
            if len(buf) < size:
                break
            t = n / SAMPLE_FPS
            dets = []
            for x, y, w, h, score in detect(buf):
                x, y = max(0.0, x), max(0.0, y)
                w, h = min(w, tw - x), min(h, th - y)
                if w > 2 and h > 2:
                    dets.append((x / tw, y / th, w / tw, h / th, score))
            frames.append((t, dets))
            n += 1
            if n % 4 == 0:
                progress("analyse", min(0.99, n / total), f"Recherche des visages… {min(99, int(100 * n / total))} %")
    finally:
        proc.stdout.close()
        proc.kill() if cancelled() else proc.wait()
    tracks = link(frames)
    # Une vignette par visage : la plus grande détection de la piste.
    for tr in tracks:
        big = max(tr["samples"], key=lambda s: s[3] * s[4])
        x, y, w, h = big[1] * tw, big[2] * th, big[3] * tw, big[4] * th
        m = 0.25
        x0, y0 = int(max(0, x - w * m)), int(max(0, y - h * m))
        x1, y1 = int(min(tw, x + w * (1 + m))), int(min(th, y + h * (1 + m)))
        tr["thumb"] = _thumb(info, big[0], (x0, y0, x1, y1), tw, th, still)
        tr["start"], tr["end"] = tr["samples"][0][0], tr["samples"][-1][0]
        del tr["score"]
    result = {"id": info["id"], "fps": SAMPLE_FPS, "tracks": tracks, "frames": n}
    cached.write_text(json.dumps(result), encoding="utf-8")
    return result


def detector(cv2, tw: int, th: int):
    """Fonction qui trouve les visages d'une image BGR brute : [(x, y, w, h, score), …] en pixels."""
    if tools.ANDROID:
        from . import android
        return android.face_detector(str(model_path()), tw, th)
    import numpy as np
    det = cv2.FaceDetectorYN.create(str(model_path()), "", (tw, th), 0.55, 0.3, 5000)

    def detect(buf: bytes) -> list:
        _, found = det.detect(np.frombuffer(buf, np.uint8).reshape(th, tw, 3))
        return [(float(f[0]), float(f[1]), float(f[2]), float(f[3]), float(f[-1]))
                for f in (found if found is not None else [])]
    return detect


def _thumb(info, t, box, tw, th, still) -> str:
    """Vignette JPEG (data URL) d'un visage, relue à l'instant t."""
    args = [tools.ffmpeg(), "-v", "error", "-nostdin"]
    if not still:
        args += ["-ss", f"{t:.3f}"]
    x0, y0, x1, y1 = box
    args += ["-i", info["path"], "-frames:v", "1",
             "-vf", f"scale={tw}:{th},crop={x1 - x0}:{y1 - y0}:{x0}:{y0},scale=96:-2",
             "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "4", "-"]
    r = tools.run(args, timeout=30)
    if r.returncode != 0 or not r.stdout:
        return ""
    return "data:image/jpeg;base64," + base64.b64encode(r.stdout).decode("ascii")


class Analyser:
    """Lance l'analyse d'une vidéo dans un fil séparé et remonte la progression."""

    def __init__(self, notify):
        self._notify = notify
        self._cancel = False
        self.busy = False

    def start(self, info: dict) -> None:
        if self.busy:
            raise FaceError("Une analyse est déjà en cours.")
        if not tools.ffmpeg():
            raise FaceError("FFmpeg n'est pas installé.")
        self.busy, self._cancel = True, False
        threading.Thread(target=self._run, args=(info,), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True

    def _run(self, info):
        try:
            res = analyse(info, lambda step, f, t: self._notify(
                "faces", {"state": "progress", "step": step, "progress": f, "text": t, "media": info["id"]}),
                lambda: self._cancel)
            self._notify("faces", {"state": "done", "media": info["id"], "result": res})
        except Exception as e:  # noqa: BLE001
            self._notify("faces", {"state": "cancelled" if self._cancel else "error",
                                   "message": str(e), "media": info["id"]})
        finally:
            self.busy = False
