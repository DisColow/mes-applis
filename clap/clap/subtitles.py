"""Sous-titres automatiques avec Whisper (whisper.cpp), entièrement sur l'ordinateur.

Rien n'est envoyé sur Internet : le son du montage est reconnu localement. À la première
utilisation, Clap télécharge le programme whisper.cpp (quelques Mo) et le modèle choisi
(de 44 à 823 Mo) dans %LOCALAPPDATA%\\Clap\\whisper.

Pour aller vite : modèles allégés (quantifiés, presque aussi précis), petit détecteur de voix
(Silero, 1 Mo) qui fait sauter à Whisper la musique et les silences, et sur téléphone seulement
les gros cœurs du processeur (les petits ralentissent tout le monde).

Whisper est lancé en découpage « un mot par segment » : on obtient chaque mot avec son
instant de début et de fin, puis on les regroupe selon le style choisi (phrases, une ligne,
quelques mots, un mot à la fois).
"""

from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import tempfile
import threading
import urllib.request
import zipfile
from pathlib import Path

from . import tools

RELEASES_API = "https://api.github.com/repos/ggml-org/whisper.cpp/releases?per_page=15"
# Binaire Windows (CPU) : nom actuel puis anciens noms, au cas où.
BIN_ASSET = re.compile(r"^whisper-(bin|blas-bin)-x64\.zip$")
BIN_FALLBACK = [
    "https://github.com/ggml-org/whisper.cpp/releases/latest/download/whisper-bin-x64.zip",
    "https://github.com/ggml-org/whisper.cpp/releases/download/v1.7.6/whisper-bin-x64.zip",
    "https://github.com/ggml-org/whisper.cpp/releases/download/v1.7.4/whisper-bin-x64.zip",
]
MODEL_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-{}.bin"
MODELS = {  # nom : (libellé, taille approximative en Mo)
    "tiny": ("Très rapide, moins précis", 44),
    "base": ("Rapide", 82),
    "small": ("Précis (conseillé)", 264),
    "medium": ("Très précis, lent", 823),
}
# Versions allégées des modèles (poids sur 8 bits) : moitié moins lourdes, presque aussi précises,
# et les plus rapides mesurées (ARM : 2,5 fois plus vite que le modèle complet ; x86 : +25 %).
# Le format 5 bits, plus petit encore, est plus lent : on ne l'utilise pas.
QUANT = {k: f"{k}-q8_0" for k in ("tiny", "base", "small", "medium")}
# Détecteur de voix : Whisper ne travaille que là où quelqu'un parle.
VAD_URL = "https://huggingface.co/ggml-org/whisper-vad/resolve/main/ggml-silero-v6.2.0.bin"
LANGUAGES = {"fr": "Français", "en": "Anglais", "es": "Espagnol", "de": "Allemand",
             "it": "Italien", "pt": "Portugais", "nl": "Néerlandais", "auto": "Détection automatique"}

STYLES = {
    "phrases": {"label": "Phrases", "max_chars": 42, "lines": 2, "max_words": 99, "max_dur": 6.0,
                "size": 5.5, "y": 0.9, "box": True, "upper": False, "color": "#ffffff"},
    "ligne": {"label": "Une ligne", "max_chars": 32, "lines": 1, "max_words": 99, "max_dur": 4.0,
              "size": 6.0, "y": 0.9, "box": True, "upper": False, "color": "#ffffff"},
    "groupes": {"label": "Quelques mots", "max_chars": 18, "lines": 1, "max_words": 3, "max_dur": 2.0,
                "size": 8.5, "y": 0.72, "box": False, "upper": True, "color": "#ffffff"},
    # TikTok : 1 ou 2 mots en gros, au centre, contour noir, le mot prononcé s'allume en jaune.
    "tiktok": {"label": "TikTok", "max_chars": 14, "lines": 1, "max_words": 2, "max_dur": 1.6,
               "size": 10.0, "y": 0.62, "box": False, "upper": True, "color": "#ffffff", "hl": "#ffe14d"},
    "mot": {"label": "Un mot par sous-titre", "max_chars": 999, "lines": 1, "max_words": 1, "max_dur": 1.5,
            "size": 12.0, "y": 0.7, "box": False, "upper": True, "color": "#ffe14d"},
}
PAUSE = 0.7          # un silence plus long coupe le sous-titre
HOLD = 0.4           # temps d'affichage gardé après le dernier mot (s'il n'y a rien derrière)
SENTENCE_END = re.compile(r"[.!?…]$")
NOISE = re.compile(r"^\s*[\[(*♪].*[\])*♪]\s*$")  # [Musique], (rires), ♪…♪


class SubtitleError(Exception):
    pass


# --- installation ------------------------------------------------------------------------------
def whisper_dir() -> Path:
    d = tools.data_dir() / "whisper"
    (d / "models").mkdir(parents=True, exist_ok=True)
    return d


def find_cli() -> str | None:
    names = ["whisper-cli" + tools.EXE, "main" + tools.EXE] if os.name == "nt" else ["whisper-cli"]
    dirs = []
    if os.environ.get("CLAP_WHISPER_DIR"):
        dirs.append(Path(os.environ["CLAP_WHISPER_DIR"]))
    dirs.append(whisper_dir() / "bin")
    for d in dirs:
        for n in names:
            if (d / n).is_file():
                return str(d / n)
    return shutil.which("whisper-cli")


def model_path(model: str) -> Path:
    return whisper_dir() / "models" / f"ggml-{QUANT.get(model, model)}.bin"


def vad_path() -> Path:
    return whisper_dir() / "models" / "ggml-silero-v6.2.0.bin"


_vad_ok: dict = {}


def cli_has_vad(cli: str) -> bool:
    """Les anciens whisper-cli (avant 1.7.6) ne connaissent pas le détecteur de voix."""
    if cli not in _vad_ok:
        try:
            r = tools.run([cli, "--help"], timeout=30)
            _vad_ok[cli] = b"--vad" in (r.stdout or b"") + (r.stderr or b"")
        except Exception:  # noqa: BLE001
            _vad_ok[cli] = False
    return _vad_ok[cli]


def big_cores(base: str = "/sys/devices/system/cpu") -> int:
    """Nombre de gros cœurs (téléphones : les petits cœurs, lents, font attendre les autres)."""
    freqs = []
    for f in Path(base).glob("cpu[0-9]*/cpufreq/cpuinfo_max_freq"):
        try:
            freqs.append(int(f.read_text().strip()))
        except (OSError, ValueError):
            pass
    if not freqs:
        return 0
    top = max(freqs)
    return sum(1 for f in freqs if f >= 0.75 * top)


def whisper_threads() -> int:
    n = os.cpu_count() or 4
    if tools.ANDROID:
        # Tous les gros cœurs, et au moins 4 : sur les puces à 2 gros cœurs, 2 petits en plus
        # aident encore (mesuré : 2 fils 22 s, 3 fils 15 s, 4 fils 12 s).
        # Toujours un cœur libre pour Android : les fils de Whisper attendent en tournant, et
        # s'ils prennent tous les cœurs ils se gênent avec le système (10 fois plus lent).
        return max(1, min(n - 1, 8, max(4, big_cores())))
    return max(1, min(8, n - 1))


def status() -> dict:
    return {"cli": bool(find_cli()),
            "models": {k: model_path(k).is_file() for k in MODELS},
            "model_list": [{"id": k, "label": v[0], "mb": v[1]} for k, v in MODELS.items()],
            "languages": [{"id": k, "label": v} for k, v in LANGUAGES.items()],
            "styles": [{"id": k, **v} for k, v in STYLES.items()]}


def pick_bin_url(releases: list) -> str | None:
    """Dans la liste des releases GitHub, le binaire Windows de la plus récente qui en a un."""
    for rel in releases or []:
        if rel.get("draft") or rel.get("prerelease"):
            continue
        assets = {a.get("name", ""): a.get("browser_download_url") for a in rel.get("assets") or []}
        for wanted in ("whisper-bin-x64.zip", "whisper-blas-bin-x64.zip"):
            if assets.get(wanted):
                return assets[wanted]
        for name, url in assets.items():
            if BIN_ASSET.match(name) and url:
                return url
    return None


def bin_urls() -> list[str]:
    urls = []
    try:
        req = urllib.request.Request(RELEASES_API, headers={"User-Agent": "Clap",
                                                            "Accept": "application/vnd.github+json"})
        with urllib.request.urlopen(req, timeout=30) as r:
            u = pick_bin_url(json.loads(r.read().decode("utf-8")))
            if u:
                urls.append(u)
    except Exception:  # noqa: BLE001 - pas d'accès à l'API : adresses connues
        pass
    return urls + [u for u in BIN_FALLBACK if u not in urls]


def _download(url: str, dest: Path, progress, label: str, cancelled) -> None:
    tmp = dest.with_name(dest.name + ".part")
    req = urllib.request.Request(url, headers={"User-Agent": "Clap"})
    try:
        r = urllib.request.urlopen(req, timeout=60)
    except Exception as e:  # noqa: BLE001
        raise SubtitleError(f"Téléchargement impossible ({e}) : {url}") from e
    with r, open(tmp, "wb") as out:
        total = int(r.headers.get("Content-Length") or 0)
        done = 0
        while True:
            if cancelled():
                break
            buf = r.read(1024 * 1024)
            if not buf:
                break
            out.write(buf)
            done += len(buf)
            if total:
                progress(done / total, f"{label}… {done // 1_000_000} / {total // 1_000_000} Mo")
    if cancelled():
        tmp.unlink(missing_ok=True)
        raise SubtitleError("Annulé.")
    tmp.replace(dest)


def extract_bin(zip_path: Path, dest: Path) -> None:
    """Sort whisper-cli.exe et ses DLL de l'archive officielle (rangés dans un sous-dossier)."""
    dest.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(zip_path) as z:
        for info in z.infolist():
            name = Path(info.filename).name
            if info.is_dir() or not (name.lower().endswith((".exe", ".dll")) or name == "whisper-cli" + tools.EXE):
                continue
            with z.open(info) as src, open(dest / name, "wb") as out:
                shutil.copyfileobj(src, out, 1024 * 1024)
    if not (dest / ("whisper-cli" + tools.EXE)).is_file():
        raise SubtitleError("Archive Whisper incomplète.")


def install(model: str, progress, cancelled=lambda: False) -> None:
    if model not in MODELS:
        raise SubtitleError("Modèle inconnu.")
    if not find_cli():
        if os.name != "nt":
            raise SubtitleError("whisper-cli introuvable (installe whisper.cpp ou règle CLAP_WHISPER_DIR).")
        z = whisper_dir() / "whisper-bin.zip"
        err = None
        for url in bin_urls():
            try:
                _download(url, z, lambda f, t: progress(0.05 * f, t), "Téléchargement de Whisper", cancelled)
                extract_bin(z, whisper_dir() / "bin")
                err = None
                break
            except SubtitleError as e:
                err = e
                if cancelled():
                    raise
            finally:
                z.unlink(missing_ok=True)
        if err:
            raise err
    if not model_path(model).is_file():
        _download(MODEL_URL.format(QUANT[model]), model_path(model), progress,
                  f"Téléchargement du modèle « {MODELS[model][0]} »", cancelled)
        # Les anciennes versions du même modèle (complète, ou 5 bits de Clap 2.3.0) ne servent plus.
        for old in [whisper_dir() / "models" / f"ggml-{model}.bin",
                    *(whisper_dir() / "models").glob(f"ggml-{model}-q5_*.bin")]:
            old.unlink(missing_ok=True)
    if not vad_path().is_file():
        try:
            _download(VAD_URL, vad_path(), progress, "Téléchargement du détecteur de voix", cancelled)
        except SubtitleError:
            if cancelled():
                raise
            # Sans détecteur, Whisper écoute tout : plus lent, mais ça marche.


# --- reconnaissance ----------------------------------------------------------------------------
def parse_words(data: dict) -> list[dict]:
    """Mots reconnus (sortie JSON de whisper-cli lancé avec -ml 1 -sow)."""
    words = []
    for seg in data.get("transcription") or []:
        text = str(seg.get("text") or "").strip()
        off = seg.get("offsets") or {}
        if not text or NOISE.match(text):
            continue
        start, end = float(off.get("from", 0)) / 1000, float(off.get("to", 0)) / 1000
        # Un signe de ponctuation isolé (« , » « ! ») rejoint le mot d'avant.
        if words and re.fullmatch(r"[^\w]+", text) and not text.startswith(("-", "«", "\"")):
            words[-1]["text"] += text if text not in ("!", "?", ":", ";", "»") else " " + text
            words[-1]["end"] = max(words[-1]["end"], end)
            continue
        if end <= start:
            end = start + 0.2
        words.append({"text": text, "start": round(start, 3), "end": round(end, 3)})
    return words


def _wrap(text: str, max_chars: int, lines: int) -> str:
    """Coupe un sous-titre en lignes équilibrées."""
    if lines < 2 or len(text) <= max_chars:
        return text
    words = text.split(" ")
    best, best_score = text, 10**9
    for i in range(1, len(words)):
        a, b = " ".join(words[:i]), " ".join(words[i:])
        score = abs(len(a) - len(b)) + (1000 if max(len(a), len(b)) > max_chars else 0)
        if score < best_score:
            best, best_score = a + "\n" + b, score
    return best


def group(words: list[dict], style: str) -> list[dict]:
    """Regroupe les mots en sous-titres selon le style : [{text, start, end}]."""
    st = STYLES.get(style) or STYLES["phrases"]

    def fits(text: str) -> bool:
        return all(len(line) <= st["max_chars"] for line in _wrap(text, st["max_chars"], st["lines"]).split("\n"))

    groups: list[list[dict]] = []
    cur: list[dict] = []
    for w in words:
        if cur:
            pause = w["start"] - cur[-1]["end"]
            if (len(cur) >= st["max_words"] or not fits(" ".join(x["text"] for x in cur + [w]))
                    or pause > PAUSE
                    or w["end"] - cur[0]["start"] > st["max_dur"]
                    or (SENTENCE_END.search(cur[-1]["text"]) and len(cur) > 0)):
                groups.append(cur)
                cur = []
        cur.append(w)
    if cur:
        groups.append(cur)

    out = []
    for i, g in enumerate(groups):
        text = " ".join(w["text"] for w in g)
        if st["max_words"] == 1:
            text = text.strip(" ,;:")
        start, end = g[0]["start"], g[-1]["end"]
        nxt = groups[i + 1][0]["start"] if i + 1 < len(groups) else None
        end = end + HOLD if nxt is None else min(max(end, min(end + HOLD, nxt)), nxt)
        if nxt is not None and nxt - end < 0.25:
            end = nxt  # on enchaîne sans trou qui clignote
        end = max(end, start + 0.15)
        if nxt is not None:
            end = min(end, nxt)
        # Moment de chaque mot (en secondes depuis le début du sous-titre) : pour les
        # sous-titres animés, où le mot prononcé s'allume.
        words_t = [{"t": (w["text"].strip(" ,;:") if st["max_words"] == 1 else w["text"]),
                    "s": round(max(0.0, w["start"] - start), 3), "e": round(max(0.05, w["end"] - start), 3)}
                   for w in g]
        out.append({"text": _wrap(text, st["max_chars"], st["lines"]),
                    "start": round(start, 3), "end": round(end, 3), "words": words_t})
    return out


def build_texts(words: list[dict], style: str, opts: dict | None = None) -> list[dict]:
    """Éléments de la piste Textes prêts à ajouter au projet."""
    opts = opts or {}
    st = STYLES.get(style) or STYLES["phrases"]
    upper = opts.get("upper", st["upper"])
    items = []
    for k, g in enumerate(group(words, style)):
        text = g["text"].upper() if upper else g["text"]
        item = {"id": f"st{k:05d}", "text": text, "start": g["start"], "end": g["end"],
                "size": float(opts.get("size") or st["size"]), "x": 0.5,
                "y": float(opts.get("y", st["y"])), "color": opts.get("color") or st["color"],
                "box": bool(opts.get("box", st["box"])), "auto": "subs",
                "words": [{**w, "t": w["t"].upper() if upper else w["t"]} for w in g["words"]]}
        if opts.get("hl") and st["max_words"] > 1:  # mot prononcé en couleur (style TikTok)
            item["hl"] = opts["hl"]
        items.append(item)
    return items


class Transcriber:
    """Fabrique le son du montage puis lance Whisper, dans un fil séparé."""

    def __init__(self, notify):
        self._notify = notify
        self._proc = None
        self._cancel = False
        self.busy = False
        self.info: dict = {}

    def start(self, project: dict, model: str, language: str, with_music: bool) -> None:
        if self.busy:
            raise SubtitleError("Une reconnaissance est déjà en cours.")
        if not tools.ffmpeg():
            raise SubtitleError("FFmpeg n'est pas installé.")
        p = dict(project)
        if not with_music:
            p["music"] = []
        p["texts"] = []
        if not p.get("clips") and not p.get("music"):
            raise SubtitleError("Le montage est vide.")
        self.busy, self._cancel = True, False
        threading.Thread(target=self._run, args=(p, model, language), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True
        p = self._proc
        if p and p.poll() is None:
            p.terminate()

    def _whisper(self, cmd):
        self._say("whisper", 0, "Reconnaissance de la parole…")
        self._proc = proc = tools.popen(cmd, cwd=str(whisper_dir()), stdout=subprocess.DEVNULL,
                                        stderr=subprocess.PIPE)
        tail: list[str] = []
        for raw in proc.stderr:
            line = raw.decode("utf-8", "replace").strip()
            tail = (tail + [line])[-15:]
            m = re.search(r"progress\s*=\s*(\d+)%", line)
            if m:
                pct = int(m.group(1))
                self._say("whisper", pct / 100, f"Reconnaissance de la parole… {pct} %")
        proc.wait()
        return proc, tail

    def _say(self, step, progress, text):
        self._notify("subs", {"state": "progress", "step": step, "progress": progress, "text": text})

    def _run(self, project, model, language):
        from .export import build_command
        work = Path(tempfile.mkdtemp(prefix="clap-subs-"))
        try:
            install(model, lambda f, t: self._say("download", f, t), lambda: self._cancel)
            # 1. Le son du montage, en WAV 16 kHz mono (le format attendu par Whisper).
            self._say("audio", 0, "Préparation du son…")
            wd = whisper_dir() / "travail"
            wd.mkdir(exist_ok=True)
            wav = wd / "son.wav"
            args, total = build_command(project, str(wav), kind="audio", fmt="wav",
                                        extra_out=["-ar", "16000", "-ac", "1"])
            r = tools.run(args, timeout=None)
            if self._cancel:
                raise SubtitleError("Annulé.")
            if r.returncode != 0 or not wav.exists():
                raise SubtitleError(tools.killed_message("FFmpeg", r.returncode) or "Impossible d'extraire le son : "
                                    + r.stderr.decode("utf-8", "replace").strip()[-300:])
            # 2. Whisper. Chemins relatifs (sans accents) : whisper-cli lit mal les chemins
            #    Windows contenant des caractères non ASCII (nom d'utilisateur accentué…).
            out_base = wd / "resultat"
            (wd / "resultat.json").unlink(missing_ok=True)
            cli = find_cli()
            threads = whisper_threads()
            cmd = [cli, "-m", os.path.relpath(model_path(model), whisper_dir()),
                   "-f", os.path.relpath(wav, whisper_dir()),
                   "-of", os.path.relpath(out_base, whisper_dir()),
                   "-oj", "-ml", "1", "-sow", "-sns", "-pp", "-t", str(threads),
                   "-l", language if language in LANGUAGES else "auto"]
            vad = ["--vad", "-vm", os.path.relpath(vad_path(), whisper_dir()), "-vsd", "300", "-vp", "200"]
            use_vad = vad_path().is_file() and cli_has_vad(cli)
            self.info = {"threads": threads, "vad": use_vad, "model": model_path(model).name}
            proc, tail = self._whisper(cmd + vad if use_vad else cmd)
            res = wd / "resultat.json"
            if not self._cancel and tools.killed_message("Whisper", proc.returncode):
                raise SubtitleError(tools.killed_message("Whisper", proc.returncode))
            if use_vad and (proc.returncode != 0 or not res.exists()) and not self._cancel:
                # Détecteur de voix en panne : on recommence en écoutant tout.
                self.info["vad"] = False
                proc, tail = self._whisper(cmd)
            if self._cancel:
                raise SubtitleError("Annulé.")
            if proc.returncode != 0 or not res.exists():
                raise SubtitleError(tools.killed_message("Whisper", proc.returncode)
                                    or "Whisper a échoué : " + " ".join(tail[-3:]))
            data = json.loads(res.read_text(encoding="utf-8", errors="replace"))
            words = parse_words(data)
            lang = (data.get("result") or {}).get("language", language)
            self._notify("subs", {"state": "done", "words": words, "language": lang,
                                  "duration": total})
        except SubtitleError as e:
            self._notify("subs", {"state": "cancelled" if self._cancel else "error", "message": str(e)})
        except Exception as e:  # noqa: BLE001
            self._notify("subs", {"state": "error", "message": str(e)})
        finally:
            shutil.rmtree(work, ignore_errors=True)
            self.busy = False
            self._proc = None
