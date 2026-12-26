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
# Voix proposées. « edge » : voix neuronales de Microsoft Edge (lecture à voix haute du
# navigateur) — les plus naturelles parmi les voix gratuites, mais il faut Internet.
# « piper » : voix libres qui tournent sur l'ordinateur, hors ligne, un peu plus synthétiques.
VOICES = {
    "henri": {"engine": "edge", "name": "fr-FR-HenriNeural", "label": "Henri (homme, posé)", "pitch": "-2Hz"},
    "remy": {"engine": "edge", "name": "fr-FR-RemyMultilingualNeural", "label": "Rémy (homme, naturel)"},
    "denise": {"engine": "edge", "name": "fr-FR-DeniseNeural", "label": "Denise (femme, posée)"},
    "vivienne": {"engine": "edge", "name": "fr-FR-VivienneMultilingualNeural", "label": "Vivienne (femme, naturelle)"},
    "homme": {"engine": "piper", "name": "tom", "quality": "medium", "label": "Tom (homme, hors ligne)"},
    "femme": {"engine": "piper", "name": "siwis", "quality": "medium", "label": "Siwis (femme, hors ligne)"},
}
DEFAULT_VOICE = "henri"
if tools.ANDROID:
    # Sur Android, les voix hors ligne sont celles du téléphone (synthèse vocale d'Android).
    VOICES["homme"] = {"engine": "android", "gender": "homme", "label": "Voix du téléphone (homme, hors ligne)"}
    VOICES["femme"] = {"engine": "android", "gender": "femme", "label": "Voix du téléphone (femme, hors ligne)"}

# Genres du mode fun : ton de la voix (débit, hauteur), pour Edge et pour Piper.
GENRES = {
    "sordide": {"rate": "-6%", "pitch": "-2Hz", "length": 1.03},
    "docu": {"rate": "-12%", "pitch": "-2Hz", "length": 1.12},
    "trailer": {"rate": "-15%", "pitch": "-12Hz", "length": 1.15},
    "pub": {"rate": "+10%", "pitch": "+3Hz", "length": 0.92},
    "asuivre": {},  # pas de voix : juste l'image figée, la musique et le bandeau
    "scratch": {"rate": "-4%", "pitch": "+0Hz", "length": 1.0},  # voix off posée, un peu blasée
}
EDGE_RATE = "-6%"   # ton de reportage : un peu plus posé
# Ton de reportage : un peu plus lent, pauses marquées entre les phrases.
LENGTH_SCALE = 1.03
SENTENCE_SILENCE = 0.45
# Voix « radio » : coupe le grave et l'extrême aigu, présence, compression, niveau fort.
# Mise en ondes légère : nettoie les basses, homogénéise le niveau (sans « métalliser »).
VOICE_FX = ("highpass=f=60,acompressor=threshold=-18dB:ratio=2:attack=15:release=250:makeup=1.5,"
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
    v = VOICES[voice]
    return voice_dir() / f"fr_FR-{v['name']}-{v['quality']}.onnx"


def status() -> dict:
    return {"piper": bool(find_piper()), "android": tools.ANDROID, "default": DEFAULT_VOICE,
            "voices": [{"id": k, "label": v["label"], "online": v["engine"] == "edge",
                        "ready": v["engine"] != "piper" or model_path(k).is_file()} for k, v in VOICES.items()]}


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
    if VOICES[voice]["engine"] != "piper":
        return  # rien à installer : voix en ligne, ou voix du téléphone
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
        v = VOICES[voice]
        name, quality, label = v["name"], v["quality"], v["label"]
        url = VOICE_URL.format(name=name, quality=quality)
        _download(url + ".json", Path(str(m) + ".json"), lambda f, t: None, "Voix", cancelled)
        _download(url, m, lambda f, t: progress(0.3 + 0.6 * f, t), f"Téléchargement de la voix « {label} »", cancelled)


def clean_text(text: str) -> str:
    """Texte lu : espaces normalisés, et un point final pour une intonation conclusive."""
    t = " ".join(str(text).replace("\r", "\n").split())
    if t and t[-1] not in ".!?…":
        t += "."
    return t


def edge_speak(text: str, voice: str, raw: Path, genre: str = "sordide") -> None:
    """Voix neuronale Microsoft Edge (service en ligne gratuit de lecture à voix haute)."""
    import asyncio
    try:
        import edge_tts
    except ImportError as e:
        raise FunError("Module edge-tts absent.") from e
    v = VOICES[voice]

    async def run():
        g = GENRES.get(genre) or {}
        kw = {"rate": g.get("rate", EDGE_RATE)}
        if g.get("pitch") or v.get("pitch"):
            kw["pitch"] = g.get("pitch") or v["pitch"]
        await edge_tts.Communicate(clean_text(text), v["name"], **kw).save(str(raw))
    try:
        asyncio.run(run())
    except Exception as e:  # noqa: BLE001
        raise FunError("Voix en ligne indisponible (pas d'Internet ?). "
                       f"Choisis une voix « hors ligne ». ({e})") from e
    if not raw.is_file() or raw.stat().st_size < 1000:
        raise FunError("La voix en ligne n'a rien renvoyé. Choisis une voix « hors ligne ».")


def synthesize(text: str, voice: str, out: Path, genre: str = "sordide") -> float:
    """Lit le texte (voix en ligne ou Piper), puis le « met en ondes ». Renvoie la durée."""
    if VOICES[voice]["engine"] == "edge":
        raw = out.with_name(out.stem + ".brut.mp3")
        edge_speak(text, voice, raw, genre)
        return _finish(raw, out)
    if VOICES[voice]["engine"] == "android":
        from . import android
        raw = out.with_name(out.stem + ".brut.wav")
        g = GENRES.get(genre) or {}
        pitch = 1.0 + float(str(g.get("pitch", "+0Hz")).removesuffix("Hz")) / 60  # -12 Hz → 0,8
        android.speak(clean_text(text), raw, VOICES[voice]["gender"], 1.0 / float(g.get("length", LENGTH_SCALE)), pitch)
        if not raw.is_file() or raw.stat().st_size < 1000:
            raise FunError("La voix du téléphone n'a rien produit (synthèse vocale d'Android indisponible ?).")
        return _finish(raw, out)
    piper = find_piper()
    if not piper:
        raise FunError("Piper n'est pas installé.")
    raw = out.with_name(out.stem + ".brut.wav")
    # Chemins relatifs depuis le dossier des voix : Piper lit mal les chemins accentués.
    cwd = voice_dir()
    rel = lambda p: os.path.relpath(p, cwd)  # noqa: E731
    cmd = [piper, "--model", rel(model_path(voice)), "--output_file", rel(raw),
           "--length_scale", str((GENRES.get(genre) or {}).get("length", LENGTH_SCALE)),
           "--sentence_silence", str(SENTENCE_SILENCE)]
    p = tools.popen(cmd, cwd=str(cwd), stdin_pipe=True)
    _, err = p.communicate((clean_text(text) + "\n").encode("utf-8"), timeout=600)
    if p.returncode != 0 or not raw.is_file() or raw.stat().st_size < 1000:
        msg = (err or b"").decode("utf-8", "replace").strip()[-300:]
        raise FunError("La synthèse vocale a échoué. " + msg)
    return _finish(raw, out)


def _finish(raw: Path, out: Path) -> float:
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


def _sources(sources: list[str], fc: str) -> list[str]:
    """Sources sonores (aevalsrc, anoisesrc) placées dans le graphe de filtres au lieu d'entrées
    « -f lavfi » : le FFmpeg d'Android est compilé sans libavdevice, donc sans « lavfi »."""
    pre = "".join(f"{src}[s{k}];" for k, src in enumerate(sources))
    for k in range(len(sources)):
        fc = fc.replace(f"[{k}:a]", f"[s{k}]")
    return ["-filter_complex", pre + fc]


def _render_music(D: str, expr: str, noise: str | None, post: str, out: Path) -> None:
    srcs = [f"aevalsrc='{expr}':s=48000:d={D}"]
    if noise:
        srcs.append(f"anoisesrc=color=pink:amplitude=0.04:d={D}:r=48000")
        fc = f"[1:a]{noise}[n];[0:a][n]amix=inputs=2:normalize=0,{post}"
    else:
        fc = f"[0:a]{post}"
    d = float(D)
    fc += (f",afade=t=in:d=0.8,afade=t=out:st={max(0.0, d - 2.0):.2f}:d=2,"
           f"loudnorm=I=-19:TP=-2:LRA=9,atrim=duration={D}")
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y", *_sources(srcs, fc),
                   "-ar", "48000", "-ac", "2", str(out)], timeout=300)
    if r.returncode != 0:
        raise FunError("Musique impossible à fabriquer.")


def _seq(freqs: list[float], step: float) -> str:
    """Fréquence qui change toutes les « step » secondes en suivant la liste (en boucle)."""
    k = f"mod(floor(t/{step}),{len(freqs)})"
    return "(" + "+".join(f"{f}*eq({k},{i})" for i, f in enumerate(freqs)) + ")"


def _note(freq: str, step: float, decay: float, harmonics=(1, 0.5, 0.25)) -> str:
    """Note pincée qui se répète toutes les « step » secondes (attaque douce, sans clic)."""
    m = f"mod(t,{step})"
    env = f"(1-exp(-200*{m}))*exp(-{decay}*{m})"
    tone = "+".join(f"{a}*sin(2*PI*{h}*{freq}*t)" for h, a in zip((1, 2, 3), harmonics))
    return f"{env}*({tone})"


def make_music(genre: str, duration: float, out: Path) -> None:
    """Musique fabriquée selon le genre (rien à télécharger, pas de droits d'auteur)."""
    if genre in (None, "", "sordide"):
        return make_ambiance(duration, out)
    d = max(2.0, duration)
    D = f"{d:.2f}"
    if genre == "docu":
        # Douceur et émerveillement : accord majeur tenu, arpège de harpe.
        pad = "+".join(f"{a}*sin(2*PI*{f}*t)" for f, a in ((130.81, .09), (164.81, .07), (196, .07), (261.63, .05)))
        harp = _note(_seq([523.25, 659.25, 783.99, 1046.5, 783.99, 659.25], 0.42), 0.42, 5, (0.22, 0.08, 0.03))
        expr = f"({pad})*(0.75+0.25*sin(2*PI*0.08*t))+{harp}"
        _render_music(D, expr, None, "aecho=0.8:0.7:300|520:0.35|0.25,lowpass=f=9000", out)
    elif genre == "trailer":
        # Bande-annonce : coups de cuivres graves « BRAAAM » toutes les 4 s, montée finale.
        m = "mod(t,4)"
        braam = "+".join(f"{a}*sin(2*PI*{f}*t)" for f, a in
                         ((55, .3), (110, .25), (165, .18), (220, .14), (330, .1), (82.41, .2), (164.81, .14), (247.2, .1)))
        env = f"(1-exp(-25*{m}))*exp(-0.9*{m})"
        hit = "(1-exp(-300*mod(t,2)))*exp(-14*mod(t,2))*(sin(2*PI*55*t)+0.7*sin(2*PI*110*t))"
        rise = f"0.06*pow(t/{D},3)*sin(2*PI*(220*t+300*t*t*t/(3*{D}*{D})))"
        expr = f"{env}*({braam})+0.5*{hit}+{rise}"
        _render_music(D, expr, "highpass=f=200,lowpass=f=4000,volume=1.5",
                      "asoftclip=type=tanh,aecho=0.8:0.8:900|1400:0.4|0.25,lowpass=f=6000", out)
    elif genre == "pub":
        # Télé-achat : accords majeurs sautillants à 120 bpm, basse qui alterne.
        chord = "+".join(f"{a}*sin(2*PI*{f}*t)" for f, a in ((523.25, .1), (659.25, .08), (783.99, .08)))
        stab = f"(1-exp(-300*mod(t,0.5)))*exp(-9*mod(t,0.5))*({chord})"
        bass = _note(_seq([130.81, 196, 174.61, 196], 0.5), 0.5, 4, (0.35, 0.15, 0.05))
        tick = "(1-exp(-400*mod(t+0.25,0.5)))*exp(-40*mod(t+0.25,0.5))*0.05*sin(2*PI*3000*t)"
        _render_music(D, f"{stab}+{bass}+{tick}", None, "aecho=0.8:0.5:120:0.2", out)
    elif genre == "asuivre":
        # « À suivre… » : riff de basse funky et guitare rythmique, façon fin d'épisode.
        bass = _note(_seq([82.41, 82.41, 98, 110, 82.41, 123.47, 110, 98], 0.25), 0.25, 6, (0.45, 0.2, 0.08))
        gtr = ("(1-exp(-400*mod(t,0.5)))*exp(-18*mod(t,0.5))*gte(mod(t,1),0.5)*"
               "(0.07*sin(2*PI*329.63*t)+0.06*sin(2*PI*415.3*t)+0.05*sin(2*PI*493.88*t))")
        _render_music(D, f"{bass}+{gtr}", None, "asoftclip=type=atan,aecho=0.8:0.4:80:0.15", out)
    elif genre == "scratch":
        make_scratch(out)
    else:
        raise FunError("Genre inconnu.")


def make_scratch(out: Path) -> None:
    """Bruit de disque rayé (« scratch ») : trois allers-retours rapides du vinyle, puis silence."""
    def chirp(f0, f1, a, b):
        return f"between(t,{a},{b})*sin(2*PI*({f0}*(t-{a})+({f1}-{f0})*(t-{a})*(t-{a})/(2*({b}-{a}))))"
    tone = "+".join(chirp(*c) for c in ((1200, 180, 0, 0.13), (180, 1600, 0.13, 0.26), (1600, 90, 0.26, 0.5)))
    env = "(1-exp(-400*t))*if(gt(t,0.5),exp(-35*(t-0.5)),1)"
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y",
                   *_sources([f"aevalsrc='0.55*({tone})*{env}':s=48000:d=1.2",
                               "anoisesrc=color=white:amplitude=0.5:d=1.2:r=48000"],
                              "[1:a]highpass=f=1200,lowpass=f=6000,volume='if(lt(t,0.5),0.5,0.5*exp(-30*(t-0.5)))':eval=frame[n];"
                              "[0:a][n]amix=inputs=2:normalize=0,asoftclip=type=tanh,loudnorm=I=-14:TP=-1.5,atrim=duration=1.2"),
                   "-ar", "48000", "-ac", "2", str(out)], timeout=60)
    if r.returncode != 0:
        raise FunError("Bruit de disque rayé impossible à fabriquer.")


def make_ambiance(duration: float, out: Path) -> None:
    """Musique de tension façon reportage : accord mineur tenu qui ondule, note aiguë
    dissonante qui monte, battement de cœur sourd, souffle. Fréquences choisies pour
    s'entendre aussi sur les haut-parleurs d'un ordinateur portable."""
    d = max(2.0, duration)
    D = f"{d:.2f}"
    swell = "(0.65+0.35*sin(2*PI*0.09*t))"
    pad = "+".join(f"{a}*sin(2*PI*{f}*t)" for f, a in ((110, 0.10), (130.81, 0.08), (164.81, 0.08),
                                                       (220, 0.07), (261.63, 0.04), (329.63, 0.03)))
    tension = f"(0.025+0.035*t/{D})*(sin(2*PI*659.25*t)+sin(2*PI*698.46*t))*(0.5+0.5*sin(2*PI*0.23*t))"
    # Battement « boum-boum » toutes les 1,15 s, attaque adoucie (pas de clic).
    env = "(1-exp(-160*{m}))*exp(-22*{m})"
    m1, m2 = "mod(t,1.15)", "mod(t-0.24,1.15)"
    beat = (f"(0.45*{env.format(m=m1)}+0.3*{env.format(m=m2)}*gte(mod(t,1.15),0.24))"
            "*(sin(2*PI*82*t)+0.6*sin(2*PI*164*t))")
    expr = f"({pad})*{swell}+{tension}+{beat}"
    r = tools.run([tools.ffmpeg(), "-v", "error", "-y",
                   *_sources([f"aevalsrc='{expr}':s=48000:d={D}",
                               f"anoisesrc=color=pink:amplitude=0.04:d={D}:r=48000"],
                              "[1:a]highpass=f=300,lowpass=f=3000[n];[0:a][n]amix=inputs=2:normalize=0,"
                              "aecho=0.8:0.6:420|700:0.3|0.2,lowpass=f=7000,"
                              f"afade=t=in:d=1.5,afade=t=out:st={max(0.0, d - 2.5):.2f}:d=2.5,"
                              f"loudnorm=I=-19:TP=-2:LRA=7,atrim=duration={D}"),
                   "-ar", "48000", "-ac", "2", str(out)], timeout=300)
    if r.returncode != 0:
        raise FunError("Ambiance impossible à fabriquer.")


class Generator:
    def __init__(self, notify, library):
        self._notify = notify
        self._library = library
        self._cancel = False
        self.busy = False

    def start(self, text: str, voice: str, ambiance: bool, genre: str = "sordide") -> None:
        if self.busy:
            raise FunError("Une génération est déjà en cours.")
        if genre not in GENRES:
            raise FunError("Genre inconnu.")
        if genre != "asuivre" and not clean_text(text):
            raise FunError("Écris le texte que la voix doit lire.")
        if not tools.ffmpeg():
            raise FunError("FFmpeg n'est pas installé.")
        self.busy, self._cancel = True, False
        threading.Thread(target=self._run, args=(text, voice, ambiance, genre), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True

    def _say(self, f, t):
        self._notify("fun", {"state": "progress", "progress": f, "text": t})

    def _run(self, text, voice, ambiance, genre):
        try:
            stamp = time.strftime("%Y%m%d-%H%M%S")
            res = {"state": "done", "genre": genre, "duration": 0.0}
            if genre != "asuivre":
                install(voice, self._say, lambda: self._cancel)
                self._say(0.92, "La voix lit le texte…")
                vfile = out_dir() / f"{genre}-{stamp}-voix.wav"
                res["duration"] = synthesize(text, voice, vfile, genre)
                res["voice"] = self._library.add(str(vfile))
            if ambiance or genre == "asuivre":
                self._say(0.97, "Musique…")
                afile = out_dir() / f"{genre}-{stamp}-musique.wav"
                make_music(genre, (res["duration"] + 2.5) if genre != "asuivre" else 5.5, afile)
                if genre == "scratch":
                    res["scratch"] = True
                res["ambiance"] = self._library.add(str(afile))
            self._notify("fun", res)
        except Exception as e:  # noqa: BLE001
            self._notify("fun", {"state": "cancelled" if self._cancel else "error", "message": str(e)})
        finally:
            self.busy = False
