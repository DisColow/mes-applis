"""Mode fun : faux reportage de faits divers « sordide ».

Une voix de synthèse lit le texte avec un ton de reportage (Piper : voix neuronales libres et
gratuites, qui tournent sur l'ordinateur), sur une ambiance angoissante fabriquée par FFmpeg.
L'interface place ensuite l'illustration (la vidéo choisie, figée, en noir et blanc, avec un
zoom lent), la voix, l'ambiance et un bandeau titre, puis la vidéo elle-même.

Piper et la voix choisie sont téléchargés à la première utilisation dans
%LOCALAPPDATA%\\Clap\\voix.
"""

from __future__ import annotations

import json
import os
import shutil
import threading
import time
import urllib.request
import zipfile
from pathlib import Path

from . import tools

PIPER_API = "https://api.github.com/repos/rhasspy/piper/releases?per_page=10"
PIPER_FALLBACK = "https://github.com/rhasspy/piper/releases/download/2023.11.14-2/piper_windows_amd64.zip"
VOICE_URL = "https://huggingface.co/rhasspy/piper-voices/resolve/main/fr/fr_FR/{name}/{quality}/fr_FR-{name}-{quality}.onnx"
VOICES = {  # id : (nom Piper, qualité, libellé)
    "homme": ("tom", "medium", "Homme (Tom)"),
    "femme": ("siwis", "medium", "Femme (Siwis)"),
}
# Ton de reportage : un peu plus lent, pauses marquées entre les phrases.
LENGTH_SCALE = 1.1
SENTENCE_SILENCE = 0.45
# Voix « radio » : coupe le grave et l'extrême aigu, présence, compression, niveau fort.
VOICE_FX = ("highpass=f=90,lowpass=f=11000,equalizer=f=3000:t=q:w=1.2:g=3,"
            "acompressor=threshold=-20dB:ratio=3.5:attack=5:release=150:makeup=2,"
            "alimiter=limit=0.95:level=false")


class FunError(Exception):
    pass


def voice_dir() -> Path:
    d = tools.data_dir() / "voix"
    d.mkdir(parents=True, exist_ok=True)
    return d


def out_dir() -> Path:
    d = tools.data_dir() / "mode-fun"
    d.mkdir(parents=True, exist_ok=True)
    return d


def find_piper() -> str | None:
    env = os.environ.get("CLAP_PIPER")
    if env and Path(env).is_file():
        return env
    for p in (voice_dir() / "piper" / ("piper" + tools.EXE), voice_dir() / ("piper" + tools.EXE)):
        if p.is_file():
            return str(p)
    return shutil.which("piper")


def model_path(voice: str) -> Path:
    name, quality, _ = VOICES[voice]
    return voice_dir() / f"fr_FR-{name}-{quality}.onnx"


def status() -> dict:
    return {"piper": bool(find_piper()),
            "voices": [{"id": k, "label": v[2], "ready": model_path(k).is_file()} for k, v in VOICES.items()]}


def pick_piper_url(releases: list) -> str | None:
    for rel in releases or []:
        if rel.get("draft"):
            continue
        for a in rel.get("assets") or []:
            if a.get("name") == "piper_windows_amd64.zip" and a.get("browser_download_url"):
                return a["browser_download_url"]
    return None


def _download(url: str, dest: Path, progress, label: str, cancelled) -> None:
    tmp = dest.with_name(dest.name + ".part")
    req = urllib.request.Request(url, headers={"User-Agent": "Clap"})
    try:
        r = urllib.request.urlopen(req, timeout=60)
    except Exception as e:  # noqa: BLE001
        raise FunError(f"Téléchargement impossible ({e}) : {url}") from e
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
        raise FunError("Annulé.")
    tmp.replace(dest)


def install(voice: str, progress, cancelled=lambda: False) -> None:
    if voice not in VOICES:
        raise FunError("Voix inconnue.")
    if not find_piper():
        if os.name != "nt":
            raise FunError("Piper introuvable (pip install piper-tts, ou règle CLAP_PIPER).")
        urls = []
        try:
            req = urllib.request.Request(PIPER_API, headers={"User-Agent": "Clap"})
            with urllib.request.urlopen(req, timeout=30) as r:
                u = pick_piper_url(json.loads(r.read().decode("utf-8")))
                if u:
                    urls.append(u)
        except Exception:  # noqa: BLE001
            pass
        if PIPER_FALLBACK not in urls:
            urls.append(PIPER_FALLBACK)
        z = voice_dir() / "piper.zip"
        err = None
        for url in urls:
            try:
                _download(url, z, lambda f, t: progress(0.3 * f, t), "Téléchargement de la synthèse vocale", cancelled)
                with zipfile.ZipFile(z) as f:
                    f.extractall(voice_dir())  # dossier « piper » : piper.exe, DLL, espeak-ng-data
                err = None
                break
            except (FunError, zipfile.BadZipFile) as e:
                err = e
                if cancelled():
                    raise
            finally:
                z.unlink(missing_ok=True)
        if err:
            raise FunError(str(err))
        if not find_piper():
            raise FunError("Archive Piper incomplète.")
    m = model_path(voice)
    if not m.is_file() or not Path(str(m) + ".json").is_file():
        name, quality, label = VOICES[voice]
        url = VOICE_URL.format(name=name, quality=quality)
        _download(url + ".json", Path(str(m) + ".json"), lambda f, t: None, "Voix", cancelled)
        _download(url, m, lambda f, t: progress(0.3 + 0.6 * f, t), f"Téléchargement de la voix « {label} »", cancelled)


def clean_text(text: str) -> str:
    """Texte lu : espaces normalisés, et un point final pour une intonation conclusive."""
    t = " ".join(str(text).replace("\r", "\n").split())
    if t and t[-1] not in ".!?…":
        t += "."
    return t


def synthesize(text: str, voice: str, out: Path) -> float:
    """Lit le texte avec Piper, puis le « met en ondes ». Renvoie la durée en secondes."""
    piper = find_piper()
    if not piper:
        raise FunError("Piper n'est pas installé.")
    raw = out.with_name(out.stem + ".brut.wav")
    # Chemins relatifs depuis le dossier des voix : Piper lit mal les chemins accentués.
    cwd = voice_dir()
    rel = lambda p: os.path.relpath(p, cwd)  # noqa: E731
    cmd = [piper, "--model", rel(model_path(voice)), "--output_file", rel(raw),
           "--length_scale", str(LENGTH_SCALE), "--sentence_silence", str(SENTENCE_SILENCE)]
    p = tools.popen(cmd, cwd=str(cwd), stdin_pipe=True)
    _, err = p.communicate((clean_text(text) + "\n").encode("utf-8"), timeout=600)
    if p.returncode != 0 or not raw.is_file() or raw.stat().st_size < 1000:
        msg = (err or b"").decode("utf-8", "replace").strip()[-300:]
        raise FunError("La synthèse vocale a échoué. " + msg)
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y", "-i", str(raw), "-af",
                   f"aresample=48000,{VOICE_FX},apad=pad_dur=0.3", "-ac", "2", str(out)], timeout=300)
    raw.unlink(missing_ok=True)
    if r.returncode != 0:
        raise FunError("Traitement de la voix impossible.")
    return wav_duration(out)


def wav_duration(path: Path) -> float:
    r = tools.run([tools.ffprobe(), "-v", "error", "-show_entries", "format=duration",
                   "-of", "default=nw=1:nk=1", str(path)], timeout=30)
    try:
        return float(r.stdout.decode().strip())
    except ValueError:
        return 0.0


def make_ambiance(duration: float, out: Path) -> None:
    """Nappe sombre et inquiétante : basses qui ondulent, souffle grave, montée finale."""
    d = max(2.0, duration)
    expr = ("0.20*sin(2*PI*55*t)*(0.65+0.35*sin(2*PI*0.11*t))"
            "+0.13*sin(2*PI*82.4*t+0.5)*(0.6+0.4*sin(2*PI*0.07*t+1))"
            "+0.07*sin(2*PI*116.5*t)*(0.5+0.5*sin(2*PI*0.05*t+2))"
            f"+0.05*sin(2*PI*(220+30*t/{d:.2f})*t)*(t/{d:.2f})")
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y",
                   "-f", "lavfi", "-i", f"aevalsrc='{expr}':s=48000:d={d:.2f}",
                   "-f", "lavfi", "-i", f"anoisesrc=color=brown:amplitude=0.25:d={d:.2f}:r=48000",
                   "-filter_complex",
                   "[1:a]lowpass=f=260,volume=0.5[n];[0:a][n]amix=inputs=2:normalize=0,"
                   f"aecho=0.8:0.7:600:0.35,afade=t=in:d=1.5,afade=t=out:st={max(0.0, d - 2.5):.2f}:d=2.5,"
                   f"alimiter=limit=0.8:level=false,atrim=duration={d:.2f}",
                   "-ac", "2", str(out)], timeout=300)
    if r.returncode != 0:
        raise FunError("Ambiance impossible à fabriquer.")


class Generator:
    def __init__(self, notify, library):
        self._notify = notify
        self._library = library
        self._cancel = False
        self.busy = False

    def start(self, text: str, voice: str, ambiance: bool) -> None:
        if self.busy:
            raise FunError("Une génération est déjà en cours.")
        if not clean_text(text):
            raise FunError("Écris le texte que la voix doit lire.")
        if not tools.ffmpeg():
            raise FunError("FFmpeg n'est pas installé.")
        self.busy, self._cancel = True, False
        threading.Thread(target=self._run, args=(text, voice, ambiance), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True

    def _say(self, f, t):
        self._notify("fun", {"state": "progress", "progress": f, "text": t})

    def _run(self, text, voice, ambiance):
        try:
            install(voice, self._say, lambda: self._cancel)
            self._say(0.92, "La voix lit le texte…")
            stamp = time.strftime("%Y%m%d-%H%M%S")
            vfile = out_dir() / f"reportage-{stamp}-voix.wav"
            dur = synthesize(text, voice, vfile)
            res = {"state": "done", "duration": dur, "voice": self._library.add(str(vfile))}
            if ambiance:
                self._say(0.97, "Ambiance…")
                afile = out_dir() / f"reportage-{stamp}-ambiance.wav"
                make_ambiance(dur + 2.5, afile)
                res["ambiance"] = self._library.add(str(afile))
            self._notify("fun", res)
        except Exception as e:  # noqa: BLE001
            self._notify("fun", {"state": "cancelled" if self._cancel else "error", "message": str(e)})
        finally:
            self.busy = False
