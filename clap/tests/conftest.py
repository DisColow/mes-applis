import os
import shutil
import subprocess
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

HAS_FFMPEG = bool(shutil.which("ffmpeg") and shutil.which("ffprobe"))
needs_ffmpeg = pytest.mark.skipif(not HAS_FFMPEG, reason="FFmpeg absent")


@pytest.fixture(autouse=True)
def data_dir(tmp_path, monkeypatch):
    monkeypatch.setenv("CLAP_DATA_DIR", str(tmp_path / "data"))
    return tmp_path / "data"


def _ff(*args):
    subprocess.run(["ffmpeg", "-v", "error", "-y", *args], check=True)


@pytest.fixture(scope="session")
def samples(tmp_path_factory):
    if not HAS_FFMPEG:
        pytest.skip("FFmpeg absent")
    d = tmp_path_factory.mktemp("samples")
    _ff("-f", "lavfi", "-i", "testsrc=size=320x240:rate=25:duration=3",
        "-f", "lavfi", "-i", "sine=frequency=440:duration=3", "-c:v", "libx264", "-pix_fmt", "yuv420p",
        "-c:a", "aac", "-shortest", str(d / "clip.mp4"))
    _ff("-f", "lavfi", "-i", "testsrc2=size=640x360:rate=30:duration=2", "-c:v", "libx264",
        "-pix_fmt", "yuv420p", str(d / "muet.mp4"))
    _ff("-f", "lavfi", "-i", "testsrc=size=320x240:rate=25:duration=2",
        "-f", "lavfi", "-i", "sine=frequency=300:duration=2", "-c:v", "mpeg4", "-c:a", "mp2",
        "-shortest", str(d / "ancien.avi"))
    _ff("-f", "lavfi", "-i", "color=c=red:size=400x300", "-frames:v", "1", str(d / "photo.png"))
    _ff("-f", "lavfi", "-i", "sine=frequency=220:duration=5", "-c:a", "libmp3lame", str(d / "musique.mp3"))
    (d / "texte.txt").write_text("pas un média")
    return d


def duration_of(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of",
                          "default=nw=1:nk=1", str(path)], capture_output=True, text=True, check=True)
    return float(out.stdout.strip())


def streams_of(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=codec_type,width,height",
                          "-of", "csv=p=0", str(path)], capture_output=True, text=True, check=True)
    return [line.split(",") for line in out.stdout.split()]
