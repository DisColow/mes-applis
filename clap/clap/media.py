"""Analyse des fichiers importés : type, durée, taille, vignette, forme d'onde, aperçu.

L'aperçu dans la fenêtre utilise le lecteur vidéo d'Edge (WebView2). Les formats qu'il ne sait
pas lire (AVI, WMV, FLV, son AC3…) reçoivent une copie légère en MP4 (« proxy ») utilisée
seulement pour l'aperçu : l'export repart toujours du fichier d'origine, en pleine qualité.
"""

from __future__ import annotations

import hashlib
import json
import threading
from pathlib import Path

from . import tools

IMAGE_EXT = {".jpg", ".jpeg", ".png", ".bmp", ".webp", ".gif", ".tif", ".tiff"}
VIDEO_EXT = {".mp4", ".mov", ".mkv", ".webm", ".avi", ".wmv", ".flv", ".m4v", ".mpg", ".mpeg",
             ".ts", ".mts", ".m2ts", ".3gp", ".ogv"}
AUDIO_EXT = {".mp3", ".wav", ".m4a", ".aac", ".flac", ".ogg", ".opus", ".wma", ".aiff", ".aif"}
SUPPORTED_EXT = IMAGE_EXT | VIDEO_EXT | AUDIO_EXT

# Ce que le lecteur d'Edge lit directement.
WEB_CONTAINERS = {"mov,mp4,m4a,3gp,3g2,mj2", "matroska,webm", "mp3", "wav", "ogg", "flac", "aac"}
WEB_VCODECS = {"h264", "vp8", "vp9", "av1", "theora"}
WEB_ACODECS = {"aac", "mp3", "opus", "vorbis", "flac", "pcm_s16le", "pcm_s24le", "pcm_f32le",
               "pcm_u8", "pcm_s32le"}


class MediaError(Exception):
    pass


def cache_dir() -> Path:
    d = tools.data_dir() / "cache"
    d.mkdir(parents=True, exist_ok=True)
    return d


def media_id(path: str) -> str:
    p = Path(path)
    try:
        st = p.stat()
        key = f"{p.resolve()}|{st.st_size}|{int(st.st_mtime)}"
    except OSError:
        key = str(p)
    return hashlib.sha1(key.encode("utf-8")).hexdigest()[:16]


def _num(v, default=0.0) -> float:
    try:
        return float(v)
    except (TypeError, ValueError):
        return default


def _fps(s: dict) -> float:
    for k in ("avg_frame_rate", "r_frame_rate"):
        v = s.get(k) or ""
        if "/" in v:
            a, b = v.split("/", 1)
            if _num(b):
                f = _num(a) / _num(b)
                if 1 <= f <= 240:
                    return round(f, 3)
    return 30.0


def parse_probe(path: str, data: dict) -> dict:
    """Transforme la sortie JSON de ffprobe en fiche média utilisée par l'interface."""
    streams = data.get("streams") or []
    fmt = data.get("format") or {}
    ext = Path(path).suffix.lower()
    v = next((s for s in streams if s.get("codec_type") == "video"
              and not (s.get("disposition") or {}).get("attached_pic")), None)
    a = next((s for s in streams if s.get("codec_type") == "audio"), None)
    duration = _num(fmt.get("duration"))
    if not duration:
        duration = max([_num(s.get("duration")) for s in streams] + [0.0])

    if v is not None and (ext in IMAGE_EXT or fmt.get("format_name", "").endswith("_pipe")
                          or fmt.get("format_name") == "image2"):
        kind = "image"
    elif v is not None:
        kind = "video"
    elif a is not None:
        kind = "audio"
    else:
        raise MediaError("Ce fichier ne contient ni image, ni vidéo, ni son.")
    if kind in ("video", "audio") and duration <= 0:
        raise MediaError("Impossible de lire la durée de ce fichier.")

    info = {
        "id": media_id(path),
        "path": str(path),
        "name": Path(path).name,
        "kind": kind,
        "duration": round(duration, 3) if kind != "image" else 0,
        "width": int(v.get("width") or 0) if v else 0,
        "height": int(v.get("height") or 0) if v else 0,
        "fps": _fps(v) if v and kind == "video" else 0,
        "has_audio": a is not None and kind != "image",
        "has_video": kind in ("video", "image"),
    }
    # Rotation des vidéos de téléphone (filmées en portrait) : on échange largeur et hauteur.
    if v:
        rot = _num((v.get("tags") or {}).get("rotate"))
        for sd in v.get("side_data_list") or []:
            if "rotation" in sd:
                rot = _num(sd.get("rotation"))
        if int(abs(rot)) % 180 == 90:
            info["width"], info["height"] = info["height"], info["width"]

    web_ok = True
    if kind == "video":
        web_ok = (fmt.get("format_name") in WEB_CONTAINERS and v.get("codec_name") in WEB_VCODECS
                  and (a is None or a.get("codec_name") in WEB_ACODECS)
                  and v.get("pix_fmt", "yuv420p") in ("yuv420p", "yuvj420p"))
    elif kind == "audio":
        web_ok = a.get("codec_name") in WEB_ACODECS
    info["needs_proxy"] = not web_ok
    return info


def probe(path: str) -> dict:
    exe = tools.ffprobe()
    if not exe:
        raise MediaError("FFmpeg n'est pas encore installé.")
    if not Path(path).is_file():
        raise MediaError("Fichier introuvable.")
    r = tools.run([exe, "-v", "error", "-print_format", "json", "-show_format", "-show_streams",
                   str(path)], timeout=60)
    if r.returncode != 0:
        raise MediaError("Format non reconnu.")
    try:
        data = json.loads(r.stdout.decode("utf-8", "replace") or "{}")
    except json.JSONDecodeError as e:
        raise MediaError("Format non reconnu.") from e
    return parse_probe(path, data)


def thumb_path(mid: str) -> Path:
    return cache_dir() / f"{mid}.jpg"


def wave_path(mid: str) -> Path:
    return cache_dir() / f"{mid}.onde2.png"  # « 2 » : plus large, échelle racine carrée


def proxy_path(mid: str, kind: str) -> Path:
    return cache_dir() / f"{mid}.proxy.{'mp4' if kind == 'video' else 'm4a'}"


def make_thumb(info: dict) -> Path | None:
    out = thumb_path(info["id"])
    if out.exists() or not info["has_video"]:
        return out if out.exists() else None
    at = min(1.0, info["duration"] / 3) if info["kind"] == "video" else 0
    args = [tools.ffmpeg(), "-v", "error", "-y"]
    if at:
        args += ["-ss", f"{at:.3f}"]
    args += ["-i", info["path"], "-frames:v", "1", "-vf", "scale=320:-2", "-q:v", "4", str(out)]
    r = tools.run(args, timeout=60)
    return out if r.returncode == 0 and out.exists() else None


def make_wave(info: dict) -> Path | None:
    out = wave_path(info["id"])
    if out.exists() or not info["has_audio"]:
        return out if out.exists() else None
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"], "-filter_complex",
                   "aformat=channel_layouts=mono,showwavespic=s=3000x80:scale=sqrt:colors=#7dd3fc",
                   "-frames:v", "1", str(out)], timeout=180)
    return out if r.returncode == 0 and out.exists() else None


def make_proxy(info: dict) -> Path | None:
    out = proxy_path(info["id"], info["kind"])
    if out.exists():
        return out
    tmp = out.with_suffix(".part" + out.suffix)
    if info["kind"] == "video":
        args = [tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"], "-map", "0:v:0",
                "-map", "0:a:0?", "-vf", "scale=-2:'min(540,ih)',format=yuv420p",
                "-c:v", "libx264", "-preset", "ultrafast", "-crf", "28", "-g", "15",
                "-c:a", "aac", "-b:a", "128k", "-ac", "2", "-movflags", "+faststart", str(tmp)]
    else:
        args = [tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"], "-vn",
                "-c:a", "aac", "-b:a", "160k", str(tmp)]
    r = tools.run(args, timeout=None)
    if r.returncode == 0 and tmp.exists():
        tmp.replace(out)
        return out
    tmp.unlink(missing_ok=True)
    return None


def voice_path(mid: str, voice: str) -> Path:
    return cache_dir() / f"{mid}.voix2-{voice}.m4a"  # « 2 » : nouvelles voix


def make_voice(info: dict, voice: str) -> Path | None:
    """Son du média avec la voix robot, pour l'aperçu (l'export applique le filtre lui-même)."""
    from .export import voice_filter
    out = voice_path(info["id"], voice)
    if out.exists() or not info.get("has_audio") or not voice_filter(voice):
        return out if out.exists() else None
    tmp = out.with_name(out.stem + ".part.m4a")
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y", "-i", info["path"], "-vn",
                   "-af", "aresample=48000,aformat=channel_layouts=stereo," + voice_filter(voice),
                   "-c:a", "aac", "-b:a", "128k", str(tmp)], timeout=None)
    if r.returncode == 0 and tmp.exists():
        tmp.replace(out)
        return out
    tmp.unlink(missing_ok=True)
    return None


class Library:
    """Médias connus de la session, et préparation en arrière-plan (vignettes, aperçus)."""

    def __init__(self, notify=None):
        self.items: dict[str, dict] = {}
        self._notify = notify or (lambda event, data: None)
        self._lock = threading.Lock()
        self._sem = threading.Semaphore(2)

    def add(self, path: str) -> dict:
        info = probe(path)
        with self._lock:
            self.items[info["id"]] = info
        info["thumb"] = thumb_path(info["id"]).exists()
        info["wave"] = wave_path(info["id"]).exists()
        info["proxy_ready"] = proxy_path(info["id"], info["kind"]).exists()
        threading.Thread(target=self._prepare, args=(dict(info),), daemon=True).start()
        return info

    def register(self, info: dict) -> None:
        """Ré-enregistre un média d'un projet rouvert (le fichier a pu bouger : on vérifie)."""
        with self._lock:
            self.items[info["id"]] = info

    def _prepare(self, info: dict) -> None:
        with self._sem:
            update = {"id": info["id"]}
            try:
                update["thumb"] = bool(make_thumb(info))
                update["wave"] = bool(make_wave(info))
                self._notify("media", update)
                if info.get("needs_proxy"):
                    update["proxy_ready"] = bool(make_proxy(info))
                    update["proxy_failed"] = not update["proxy_ready"]
                    self._notify("media", update)
            except Exception as e:  # noqa: BLE001 - un aperçu raté ne doit rien casser
                update["error"] = str(e)
                self._notify("media", update)

    def playable_file(self, mid: str) -> Path | None:
        info = self.items.get(mid)
        if not info:
            return None
        if info.get("needs_proxy"):
            p = proxy_path(mid, info["kind"])
            return p if p.exists() else None
        return Path(info["path"])
