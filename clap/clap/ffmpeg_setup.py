"""Installation de FFmpeg au premier lancement (téléchargé une seule fois, ~90 Mo).

FFmpeg n'est pas inclus dans Clap.exe pour que l'exe reste petit et démarre vite.
Il est rangé dans %LOCALAPPDATA%\\Clap\\ffmpeg. Un ffmpeg.exe posé à côté de Clap.exe,
ou présent dans le PATH, est utilisé directement.
"""

from __future__ import annotations

import shutil
import threading
import urllib.request
import zipfile
from pathlib import Path

from . import tools

SOURCES = [
    "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.zip",
    "https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-win64-gpl.zip",
]


def extract(zip_path: Path, dest: Path) -> None:
    """Sort ffmpeg.exe et ffprobe.exe de l'archive (où qu'ils soient dedans)."""
    dest.mkdir(parents=True, exist_ok=True)
    wanted = {"ffmpeg.exe", "ffprobe.exe"}
    found = set()
    with zipfile.ZipFile(zip_path) as z:
        for info in z.infolist():
            name = Path(info.filename).name.lower()
            if name in wanted and name not in found:
                tmp = dest / (name + ".part")
                with z.open(info) as src, open(tmp, "wb") as out:
                    shutil.copyfileobj(src, out, 1024 * 1024)
                tmp.replace(dest / name)
                found.add(name)
    if found != wanted:
        raise RuntimeError("Archive FFmpeg incomplète.")


def install(progress) -> None:
    """Télécharge et installe FFmpeg ; progress(fraction 0-1, texte) est appelé régulièrement."""
    dest = tools.ffmpeg_dir()
    dest.mkdir(parents=True, exist_ok=True)
    zip_path = dest / "ffmpeg-download.zip"
    last_err = None
    for url in SOURCES:
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Clap"})
            with urllib.request.urlopen(req, timeout=30) as r, open(zip_path, "wb") as out:
                total = int(r.headers.get("Content-Length") or 0)
                done = 0
                while True:
                    buf = r.read(512 * 1024)
                    if not buf:
                        break
                    out.write(buf)
                    done += len(buf)
                    if total:
                        progress(0.95 * done / total,
                                 f"Téléchargement de FFmpeg… {done // 1_000_000} / {total // 1_000_000} Mo")
            progress(0.96, "Installation…")
            extract(zip_path, dest)
            zip_path.unlink(missing_ok=True)
            progress(1.0, "FFmpeg est prêt.")
            return
        except Exception as e:  # noqa: BLE001 - on essaie la source suivante
            last_err = e
            zip_path.unlink(missing_ok=True)
    raise RuntimeError(f"Téléchargement impossible ({last_err}).")


def install_async(notify) -> None:
    def run():
        try:
            install(lambda f, t: notify("ffmpeg", {"state": "progress", "progress": f, "text": t}))
            notify("ffmpeg", {"state": "ready"})
        except Exception as e:  # noqa: BLE001
            notify("ffmpeg", {"state": "error", "message": str(e)})
    threading.Thread(target=run, daemon=True).start()
