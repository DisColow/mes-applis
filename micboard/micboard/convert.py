"""Conversion des vidéos (et des formats audio non pris en charge) en fichiers audio lisibles.

PyAV (les bibliothèques de ffmpeg) décode la première piste audio, la remet en stéréo, puis
soundfile l'écrit en MP3, OGG, FLAC ou WAV. Rien à installer à part : PyAV est embarqué dans l'exe.
"""

from __future__ import annotations

from pathlib import Path
from typing import Callable

from .library import is_audio

# Vidéos, et formats audio que soundfile ne sait pas lire : on les convertit à l'import.
CONVERTIBLE = {
    ".mp4", ".m4v", ".mkv", ".webm", ".avi", ".mov", ".flv", ".wmv", ".mpg", ".mpeg", ".ts", ".mts",
    ".m2ts", ".3gp", ".ogv", ".vob",
    ".m4a", ".aac", ".wma", ".opus", ".amr", ".mka", ".ac3", ".alac",
}
# format proposé -> (format soundfile, sous-type, extension)
FORMATS = {
    "mp3": ("MP3", "MPEG_LAYER_III", ".mp3"),
    "ogg": ("OGG", "VORBIS", ".ogg"),
    "flac": ("FLAC", "PCM_16", ".flac"),
    "wav": ("WAV", "PCM_16", ".wav"),
}
FORMAT_LABELS = {"mp3": "MP3 (léger, conseillé)", "ogg": "OGG Vorbis (léger)",
                 "flac": "FLAC (sans perte)", "wav": "WAV (sans perte, gros fichiers)"}
VALID_RATES = (8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000)  # celles du MP3


class ConvertError(Exception):
    pass


def is_convertible(path) -> bool:
    p = Path(path)
    return p.suffix.lower() in CONVERTIBLE and not is_audio(p)


def unique_path(path: Path) -> Path:
    """« clip.mp3 », sinon « clip (2).mp3 », « clip (3).mp3 »…"""
    if not path.exists():
        return path
    i = 2
    while True:
        candidate = path.with_name(f"{path.stem} ({i}){path.suffix}")
        if not candidate.exists():
            return candidate
        i += 1


def output_path(src, dest_dir, fmt: str = "mp3") -> Path:
    return unique_path(Path(dest_dir) / (Path(src).stem + FORMATS.get(fmt, FORMATS["mp3"])[2]))


def extract_audio(src, dest: Path, fmt: str = "mp3",
                  progress: Callable[[float], None] = lambda _p: None) -> Path:
    """Écrit la première piste audio de `src` dans `dest` (au format `fmt`). Renvoie `dest`.

    `progress` reçoit l'avancement entre 0 et 1 (si la durée est connue)."""
    import av
    import numpy as np
    import soundfile as sf

    sf_format, subtype, _ext = FORMATS.get(fmt, FORMATS["mp3"])
    dest = Path(dest)
    dest.parent.mkdir(parents=True, exist_ok=True)
    try:
        container = av.open(str(src))
    except Exception as e:
        raise ConvertError(f"fichier illisible ({e})") from e
    written = 0
    try:
        if not container.streams.audio:
            raise ConvertError("pas de piste audio dans ce fichier")
        stream = container.streams.audio[0]
        rate = int(stream.rate or stream.codec_context.sample_rate or 48000)
        rate = min(VALID_RATES, key=lambda r: abs(r - rate)) if fmt == "mp3" else rate
        duration = None
        if stream.duration and stream.time_base:
            duration = float(stream.duration * stream.time_base)
        elif container.duration:
            duration = container.duration / 1_000_000
        resampler = av.AudioResampler(format="flt", layout="stereo", rate=rate)
        title = (container.metadata or {}).get("title", "")

        tmp = dest.with_name(dest.name + ".part")
        with sf.SoundFile(str(tmp), "w", rate, 2, format=sf_format, subtype=subtype) as out:
            if title:
                try:
                    out.title = title  # garde le titre de la vidéo, quand il existe
                except Exception:
                    pass

            def write(frames):
                nonlocal written
                for f in frames:
                    data = f.to_ndarray().reshape(-1, 2).astype(np.float32)  # stéréo entrelacé
                    out.write(data)
                    written += len(data)

            for frame in container.decode(stream):
                write(resampler.resample(frame))
                if duration:
                    progress(min(1.0, written / rate / duration))
            write(resampler.resample(None))  # vide ce qui reste dans le rééchantillonneur
        if not written:
            tmp.unlink(missing_ok=True)
            raise ConvertError("la piste audio est vide")
        tmp.replace(dest)
    except ConvertError:
        raise
    except Exception as e:
        raise ConvertError(f"conversion impossible ({e})") from e
    finally:
        container.close()
        part = dest.with_name(dest.name + ".part")
        if part.exists():
            part.unlink(missing_ok=True)
    progress(1.0)
    return dest
