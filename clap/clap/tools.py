"""Localisation et lancement de FFmpeg / FFprobe (sans fenêtre console sous Windows)."""

from __future__ import annotations

import os
import shutil
import subprocess
import sys
from pathlib import Path

from . import APP

EXE = ".exe" if os.name == "nt" else ""
NO_WINDOW = 0x08000000 if os.name == "nt" else 0  # CREATE_NO_WINDOW
# Version Android (Chaquopy) : réglée par le lanceur de l'appli (clap/android.py).
ANDROID = bool(os.environ.get("CLAP_ANDROID"))


def data_dir() -> Path:
    """Dossier de travail de Clap (FFmpeg téléchargé, vignettes, sauvegarde automatique)."""
    if os.name == "nt":
        base = Path(os.environ.get("LOCALAPPDATA") or Path.home() / "AppData" / "Local")
    else:
        base = Path(os.environ.get("XDG_DATA_HOME") or Path.home() / ".local" / "share")
    d = Path(os.environ.get("CLAP_DATA_DIR") or base / APP)
    d.mkdir(parents=True, exist_ok=True)
    return d


def ffmpeg_dir() -> Path:
    return data_dir() / "ffmpeg"


def _candidates(name: str) -> list[Path]:
    exe = name + EXE
    out: list[Path] = []
    env = os.environ.get("CLAP_FFMPEG_DIR")
    if env:
        out.append(Path(env) / exe)
    out.append(Path(sys.executable).resolve().parent / exe)  # à côté de Clap.exe
    out.append(ffmpeg_dir() / exe)
    found = shutil.which(name)
    if found:
        out.append(Path(found))
    return out


def find(name: str) -> str | None:
    for p in _candidates(name):
        if p.is_file():
            return str(p)
    return None


def ffmpeg() -> str | None:
    return find("ffmpeg")


def ffprobe() -> str | None:
    return find("ffprobe")


def ready() -> bool:
    return bool(ffmpeg() and ffprobe())


def run(args: list[str], timeout: float | None = 120) -> subprocess.CompletedProcess:
    return subprocess.run(args, capture_output=True, timeout=timeout, creationflags=NO_WINDOW,
                          stdin=subprocess.DEVNULL)


def popen(args: list[str], stdin_pipe: bool = False, **kw) -> subprocess.Popen:
    if stdin_pipe:  # texte envoyé sur l'entrée standard ; erreurs récupérées
        kw.setdefault("stdout", subprocess.DEVNULL)
        kw.setdefault("stderr", subprocess.PIPE)
    return subprocess.Popen(args, creationflags=NO_WINDOW,
                            stdin=subprocess.PIPE if stdin_pipe else subprocess.DEVNULL, **kw)


def killed_message(prog: str, returncode: int) -> str | None:
    """Message clair si « prog » a été tué par le système (code de retour négatif = signal)."""
    if returncode is None or returncode >= 0:
        return None
    return (f"{prog} a été arrêté par le téléphone (signal {-returncode}) : il a fermé ce travail "
            "en arrière-plan. Garde Clap ouvert ou vois « Travail en arrière-plan » dans le panneau Montage.")
