"""Autotest de l'exe compilé : `MicBoard.exe --selftest rapport.txt`.

Lancé par la compilation sur GitHub, il vérifie que l'exe embarque bien ce dont il a besoin
(conversion des vidéos, lecture des sons, fenêtre, icône de notification) avant de publier la release.
Code de sortie 0 si tout va bien, 1 sinon ; le détail est écrit dans le rapport.
"""

from __future__ import annotations

import sys
import tempfile
import traceback
from pathlib import Path


def _make_clip(path: Path) -> None:
    """Petit fichier vidéo/son (AAC dans un MP4) fabriqué avec PyAV, sans outil externe."""
    import av
    import numpy as np
    with av.open(str(path), "w") as c:
        a = c.add_stream("aac", rate=44100)
        a.layout = "stereo"
        t = np.arange(44100) / 44100
        tone = (np.sin(2 * np.pi * 440 * t) * 0.5).astype(np.float32)
        for start in range(0, len(tone), 1024):
            chunk = tone[start:start + 1024]
            frame = av.AudioFrame.from_ndarray(np.vstack([chunk, chunk]), format="fltp", layout="stereo")
            frame.sample_rate, frame.pts = 44100, start
            for packet in a.encode(frame):
                c.mux(packet)
        for packet in a.encode():
            c.mux(packet)


def run(report: Path) -> int:
    lines, ok = [], True

    def check(name, fn):
        nonlocal ok
        try:
            detail = fn()
            lines.append(f"OK    {name}{' : ' + str(detail) if detail else ''}")
        except Exception:
            ok = False
            lines.append(f"ÉCHEC {name}\n{traceback.format_exc()}")

    def convert_video():
        import soundfile as sf
        from .convert import extract_audio
        with tempfile.TemporaryDirectory() as tmp:
            clip = Path(tmp) / "clip.mp4"
            _make_clip(clip)
            out = extract_audio(clip, Path(tmp) / "clip.mp3", "mp3")
            info = sf.info(str(out))
            assert 0.9 < info.duration < 1.2 and info.channels == 2, info
            return f"{info.duration:.2f} s, {info.samplerate} Hz"

    check("conversion vidéo -> MP3 (PyAV + soundfile)", convert_video)
    check("interface (pywebview)", lambda: __import__("webview") and "importé")
    check("icône de notification (pystray)", lambda: __import__("pystray") and "importé")
    check("métadonnées (mutagen)", lambda: __import__("mutagen") and "importé")
    check("fichiers de l'interface", lambda: _ui_files())
    report.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return 0 if ok else 1


def _ui_files() -> str:
    from .app import assets_dir, ui_dir
    for f in (ui_dir() / "index.html", ui_dir() / "app.js", ui_dir() / "style.css", assets_dir() / "micboard.png"):
        assert f.exists(), f"manquant : {f}"
    return "présents"


def main(argv: list[str]) -> None:
    i = argv.index("--selftest")
    report = Path(argv[i + 1]) if len(argv) > i + 1 else Path("selftest.txt")
    sys.exit(run(report))
