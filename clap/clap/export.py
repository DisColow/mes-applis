"""Export du montage avec FFmpeg : construction de la commande et suivi de la progression.

Le projet (voir project.py) contient trois pistes :
- « clips » : la piste principale, vidéos et images mises bout à bout ;
- « music » : des sons (musique, voix off) posés à un instant donné, mixés par-dessus ;
- « texts » : des textes affichés par-dessus l'image entre deux instants.
"""

from __future__ import annotations

import os
import re
import tempfile
import threading
from pathlib import Path

from . import tools
from .project import clip_length, main_length, music_end

VIDEO_FORMATS = {"mp4", "mkv", "webm"}
AUDIO_FORMATS = {"mp3", "wav", "m4a", "flac"}
QUALITY = {  # preset x264, CRF x264, CRF VP9, débit audio
    "rapide": ("veryfast", 24, 36, "160k"),
    "normale": ("medium", 21, 32, "192k"),
    "haute": ("slow", 18, 28, "256k"),
}
SR = 48000


class ExportError(Exception):
    pass


def _f(x: float) -> str:
    return f"{max(0.0, x):.3f}"


def _esc_path(p: str) -> str:
    """Chemin de fichier pour une option de filtre FFmpeg (fontfile=, textfile=)."""
    p = str(p).replace("\\", "/").replace(":", "\\:").replace("'", "\\'")
    return f"'{p}'"


def default_font() -> str | None:
    cands = []
    if os.name == "nt":
        windir = os.environ.get("WINDIR", "C:/Windows")
        cands += [f"{windir}/Fonts/segoeuib.ttf", f"{windir}/Fonts/arialbd.ttf",
                  f"{windir}/Fonts/arial.ttf"]
    cands += ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", "/Library/Fonts/Arial.ttf"]
    return next((c for c in cands if Path(c).is_file()), None)


def output_size(project: dict, resolution) -> tuple[int, int]:
    """Taille de l'image exportée.

    Le format du montage est celui choisi (project["canvas"] : taille d'un élément ou format
    tout fait), sinon celui de la 1re vidéo. « resolution » (1080, 720…) fixe le petit côté :
    720 donne 1280×720 en paysage et 720×1280 en portrait.
    """
    w, h = canvas_size(project)
    if resolution not in (None, "", "source"):
        target = int(resolution)
        k = target / min(w, h)
        w, h = w * k, h * k
    # Pas plus grand que la 4K, et des dimensions paires (obligatoire en H.264).
    scale = min(1.0, 3840 / max(w, h))
    w, h = w * scale, h * scale
    return max(2, int(round(w / 2)) * 2), max(2, int(round(h / 2)) * 2)


def canvas_size(project: dict) -> tuple[float, float]:
    cv = project.get("canvas") or {}
    try:
        if float(cv.get("w") or 0) > 0 and float(cv.get("h") or 0) > 0:
            return float(cv["w"]), float(cv["h"])
    except (TypeError, ValueError):
        pass
    media = {m["id"]: m for m in project.get("media", [])}
    for c in project.get("clips", []):
        m = media.get(c["media"])
        if m and m.get("width") and m.get("height"):
            return float(m["width"]), float(m["height"])
    return 1920.0, 1080.0


def track_volume(project: dict, track: str) -> float:
    """Volume d'une piste entière : « video » (le son des vidéos) ou « music » (piste Son)."""
    t = (project.get("tracks") or {}).get(track) or {}
    if t.get("mute"):
        return 0.0
    try:
        return max(0.0, min(2.0, float(t.get("volume", 1.0))))
    except (TypeError, ValueError):
        return 1.0


def fit_filter(fit: str | None, W: int, H: int) -> str:
    """Mise à la taille du montage : entière (bandes noires), remplir (recadrer) ou étirer."""
    if fit == "remplir":
        return (f"scale={W}:{H}:force_original_aspect_ratio=increase:eval=frame,"
                f"crop={W}:{H},setsar=1")
    if fit == "etirer":
        return f"scale={W}:{H}:eval=frame,setsar=1"
    return (f"scale={W}:{H}:force_original_aspect_ratio=decrease:eval=frame,"
            f"pad={W}:{H}:(ow-iw)/2:(oh-ih)/2:color=black,setsar=1")


def output_fps(project: dict) -> float:
    media = {m["id"]: m for m in project.get("media", [])}
    for c in project.get("clips", []):
        m = media.get(c["media"])
        if m and m.get("kind") == "video" and m.get("fps"):
            return min(60.0, max(10.0, round(float(m["fps"]), 3)))
    return 30.0


def _atempo(speed: float) -> str:
    parts = []
    s = speed
    while s > 2.0:
        parts.append("atempo=2.0")
        s /= 2.0
    while s < 0.5:
        parts.append("atempo=0.5")
        s /= 0.5
    if abs(s - 1.0) > 1e-6:
        parts.append(f"atempo={s:.4f}")
    return ",".join(parts)


def total_duration(project: dict, kind: str) -> float:
    main = main_length(project)
    if kind == "video":
        return main
    return max(main, music_end(project))


def build_command(project: dict, out_path: str, kind: str = "video", fmt: str = "mp4",
                  resolution="source", quality: str = "normale", workdir: str | None = None,
                  extra_out: list[str] | None = None) -> tuple[list[str], float]:
    """Renvoie (arguments ffmpeg, durée totale en secondes)."""
    if kind not in ("video", "audio"):
        raise ExportError("Type d'export inconnu.")
    if kind == "video" and fmt not in VIDEO_FORMATS:
        raise ExportError("Format vidéo inconnu.")
    if kind == "audio" and fmt not in AUDIO_FORMATS:
        raise ExportError("Format audio inconnu.")
    media = {m["id"]: m for m in project.get("media", [])}
    clips = [c for c in project.get("clips", []) if c.get("media") in media]
    music = [m for m in project.get("music", []) if m.get("media") in media
             and media[m["media"]].get("has_audio")]
    total = total_duration(project, kind)
    if kind == "video" and not clips:
        raise ExportError("Ajoute au moins une vidéo ou une image dans la piste principale.")
    if total <= 0:
        raise ExportError("Le montage est vide.")

    preset, crf, vp9_crf, abr = QUALITY.get(quality, QUALITY["normale"])
    W, H = output_size(project, resolution)
    fps = output_fps(project)
    want_video = kind == "video"
    wd = Path(workdir or tempfile.mkdtemp(prefix="clap-"))
    wd.mkdir(parents=True, exist_ok=True)
    args = [tools.ffmpeg() or "ffmpeg", "-hide_banner", "-y", "-nostdin"]
    graph: list[str] = []
    n_in = 0
    pairs: list[str] = []

    for i, c in enumerate(clips):
        m = media[c["media"]]
        length = clip_length(c, m)
        speed = float(c.get("speed") or 1.0) if m["kind"] == "video" else 1.0
        fin = min(float(c.get("fade_in") or 0), length / 2)
        fout = min(float(c.get("fade_out") or 0), length / 2)
        if m["kind"] == "image":
            if want_video:
                args += ["-loop", "1", "-framerate", f"{fps:g}", "-t", _f(length), "-i", m["path"]]
        else:
            src_in = float(c.get("in") or 0)
            args += ["-ss", _f(src_in), "-t", _f(length * speed), "-i", m["path"]]
        idx = None
        if m["kind"] == "video" or want_video:
            idx = n_in
            n_in += 1
        if want_video:
            v = (f"[{idx}:v:0]setpts=(PTS-STARTPTS)/{speed:.4f},"
                 f"{fit_filter(c.get('fit'), W, H)},fps={fps:g},"
                 f"format=yuv420p,trim=duration={_f(length)}")
            if fin > 0:
                v += f",fade=t=in:st=0:d={_f(fin)}"
            if fout > 0:
                v += f",fade=t=out:st={_f(length - fout)}:d={_f(fout)}"
            graph.append(v + f"[v{i}]")
        vol = 0.0 if c.get("mute") else float(c.get("volume", 1.0)) * track_volume(project, "video")
        if m["kind"] == "video" and m.get("has_audio") and vol > 0:
            a = f"[{idx}:a:0]asetpts=PTS-STARTPTS,aresample={SR},aformat=sample_fmts=fltp:channel_layouts=stereo"
            tempo = _atempo(speed)
            if tempo:
                a += "," + tempo
            a += f",volume={vol:.3f}"
            if fin > 0:
                a += f",afade=t=in:st=0:d={_f(fin)}"
            if fout > 0:
                a += f",afade=t=out:st={_f(length - fout)}:d={_f(fout)}"
            a += f",apad,atrim=duration={_f(length)}"
        else:
            a = f"anullsrc=r={SR}:cl=stereo,atrim=duration={_f(length)},aformat=sample_fmts=fltp"
        graph.append(a + f"[a{i}]")
        pairs.append(f"[v{i}][a{i}]" if want_video else f"[a{i}]")

    if clips:
        graph.append("".join(pairs) + f"concat=n={len(clips)}:v={1 if want_video else 0}:a=1"
                     + ("[vcat][acat]" if want_video else "[acat]"))
        graph.append(f"[acat]apad,atrim=duration={_f(total)}[abase]")
    else:
        graph.append(f"anullsrc=r={SR}:cl=stereo,atrim=duration={_f(total)},"
                     "aformat=sample_fmts=fltp[abase]")

    mix = ["[abase]"]
    for j, mu in enumerate(music):
        m = media[mu["media"]]
        start = max(0.0, float(mu.get("start") or 0))
        if start >= total:
            continue
        length = min(clip_length(mu, m), total - start)
        if length <= 0:
            continue
        args += ["-ss", _f(float(mu.get("in") or 0)), "-t", _f(length), "-i", m["path"]]
        idx = n_in
        n_in += 1
        vol = 0.0 if mu.get("mute") else float(mu.get("volume", 1.0)) * track_volume(project, "music")
        a = (f"[{idx}:a:0]asetpts=PTS-STARTPTS,aresample={SR},"
             f"aformat=sample_fmts=fltp:channel_layouts=stereo,volume={vol:.3f}")
        fin = min(float(mu.get("fade_in") or 0), length / 2)
        fout = min(float(mu.get("fade_out") or 0), length / 2)
        if fin > 0:
            a += f",afade=t=in:st=0:d={_f(fin)}"
        if fout > 0:
            a += f",afade=t=out:st={_f(length - fout)}:d={_f(fout)}"
        ms = int(round(start * 1000))
        if ms:
            a += f",adelay={ms}|{ms}"
        graph.append(a + f"[m{j}]")
        mix.append(f"[m{j}]")
    if len(mix) > 1:
        graph.append("".join(mix) + f"amix=inputs={len(mix)}:duration=first:dropout_transition=0:"
                     "normalize=0,alimiter=limit=0.97:level=false[aout]")
    else:
        graph.append("[abase]anull[aout]")

    vout = "[vcat]"
    if want_video:
        texts = [t for t in project.get("texts", []) if str(t.get("text", "")).strip()]
        font = default_font()
        if texts and font:
            chain = []
            for k, t in enumerate(texts):
                tf = wd / f"texte{k}.txt"
                tf.write_text(str(t["text"]).replace("\r\n", "\n"), encoding="utf-8")
                s, e = float(t.get("start") or 0), float(t.get("end") or 0)
                size = max(8, int(round(H * float(t.get("size") or 8) / 100)))
                color = _color(t.get("color"))
                x, y = float(t.get("x", 0.5)), float(t.get("y", 0.85))
                dt = (f"drawtext=fontfile={_esc_path(font)}:textfile={_esc_path(str(tf))}:expansion=none"
                      f":fontsize={size}:fontcolor={color}:line_spacing={size // 5}"
                      f":x=(w-text_w)*{x:.4f}:y=(h-text_h)*{y:.4f}"
                      f":enable='between(t,{s:.3f},{e:.3f})'")
                if t.get("box", True):
                    dt += f":box=1:boxcolor=black@0.45:boxborderw={max(4, size // 4)}"
                else:
                    dt += f":borderw={max(1, size // 18)}:bordercolor=black@0.8"
                chain.append(dt)
            graph.append("[vcat]" + ",".join(chain) + "[vtxt]")
            vout = "[vtxt]"

    fc = ";".join(graph)
    if len(fc) > 6000:
        # Graphe trop long pour une ligne de commande Windows (beaucoup de sous-titres) :
        # FFmpeg le lit dans un fichier.
        script = wd / "filtres.txt"
        script.write_text(fc, encoding="utf-8")
        opt = "-/filter_complex" if ffmpeg_major() >= 7 else "-filter_complex_script"
        args += [opt, str(script)]
    else:
        args += ["-filter_complex", fc]
    if want_video:
        args += ["-map", vout, "-map", "[aout]", "-t", _f(total), "-r", f"{fps:g}"]
        if fmt == "webm":
            args += ["-c:v", "libvpx-vp9", "-crf", str(vp9_crf), "-b:v", "0", "-row-mt", "1",
                     "-deadline", "good", "-cpu-used", "4" if quality != "haute" else "2",
                     "-c:a", "libopus", "-b:a", abr]
        else:
            args += ["-c:v", "libx264", "-preset", preset, "-crf", str(crf), "-pix_fmt", "yuv420p",
                     "-c:a", "aac", "-b:a", abr]
            if fmt == "mp4":
                args += ["-movflags", "+faststart"]
    else:
        args += ["-map", "[aout]", "-t", _f(total), "-vn"]
        if fmt == "mp3":
            args += ["-c:a", "libmp3lame", "-b:a", "320k" if quality == "haute" else abr]
        elif fmt == "wav":
            args += ["-c:a", "pcm_s16le"]
        elif fmt == "flac":
            args += ["-c:a", "flac"]
        else:
            args += ["-c:a", "aac", "-b:a", abr]
    args += list(extra_out or [])
    args += ["-progress", "pipe:1", "-nostats", "-loglevel", "error", str(out_path)]
    return args, total


_FF_MAJOR: dict[str, int] = {}


def ffmpeg_major() -> int:
    exe = tools.ffmpeg() or "ffmpeg"
    if exe not in _FF_MAJOR:
        major = 0
        try:
            out = tools.run([exe, "-version"], timeout=20).stdout.decode("utf-8", "replace")
            m = re.search(r"ffmpeg version n?(\d+)\.", out)
            major = int(m.group(1)) if m else 99  # version de développement (git-…) : récente
        except (OSError, ValueError):
            pass
        _FF_MAJOR[exe] = major
    return _FF_MAJOR[exe]


def _color(c) -> str:
    c = str(c or "#ffffff").strip()
    if re.fullmatch(r"#[0-9a-fA-F]{6}", c):
        return "0x" + c[1:]
    return "white"


class Exporter:
    """Lance un export dans un fil d'exécution séparé et remonte la progression (0 à 1)."""

    def __init__(self, notify):
        self._notify = notify
        self._proc = None
        self._cancel = False
        self.busy = False

    def start(self, project: dict, out_path: str, **opts) -> None:
        if self.busy:
            raise ExportError("Un export est déjà en cours.")
        if not tools.ffmpeg():
            raise ExportError("FFmpeg n'est pas installé.")
        workdir = tempfile.mkdtemp(prefix="clap-export-")
        args, total = build_command(project, out_path, workdir=workdir, **opts)
        self.busy = True
        self._cancel = False
        threading.Thread(target=self._run, args=(args, total, out_path), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True
        p = self._proc
        if p and p.poll() is None:
            try:
                p.stdin and p.stdin.close()
            except OSError:
                pass
            p.terminate()

    def _run(self, args, total, out_path):
        import subprocess
        err_lines: list[str] = []
        tmp = Path(out_path)
        try:
            self._proc = proc = tools.popen(args, stdout=subprocess.PIPE, stderr=subprocess.PIPE)

            def read_err():
                for line in proc.stderr:
                    err_lines.append(line.decode("utf-8", "replace").rstrip())
                    del err_lines[:-30]
            t = threading.Thread(target=read_err, daemon=True)
            t.start()
            last = -1.0
            for raw in proc.stdout:
                line = raw.decode("utf-8", "replace").strip()
                if line.startswith("out_time_us=") or line.startswith("out_time_ms="):
                    try:
                        sec = int(line.split("=", 1)[1]) / 1_000_000
                    except ValueError:
                        continue
                    frac = min(0.999, max(0.0, sec / total)) if total else 0
                    if frac - last >= 0.005:
                        last = frac
                        self._notify("export", {"state": "progress", "progress": frac})
            proc.wait()
            t.join(timeout=2)
            if self._cancel:
                tmp.unlink(missing_ok=True)
                self._notify("export", {"state": "cancelled"})
            elif proc.returncode == 0 and tmp.exists():
                self._notify("export", {"state": "done", "path": str(tmp),
                                        "size": tmp.stat().st_size})
            else:
                msg = next((ln for ln in reversed(err_lines) if ln.strip()), "erreur inconnue")
                self._notify("export", {"state": "error", "message": msg})
        except Exception as e:  # noqa: BLE001
            self._notify("export", {"state": "error", "message": str(e)})
        finally:
            self.busy = False
            self._proc = None
