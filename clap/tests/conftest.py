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


@pytest.fixture(scope="session")
def face_video(tmp_path_factory):
    """Vidéo de 4 s où un visage (photo libre de droits de scikit-image) se déplace.

    Sur la CI, le workflow la prépare et donne son chemin dans CLAP_FACE_VIDEO."""
    env = os.environ.get("CLAP_FACE_VIDEO")
    if env and Path(env).is_file():
        return Path(env)
    if not HAS_FFMPEG:
        pytest.skip("FFmpeg absent")
    try:
        from skimage import data as skdata
        from PIL import Image
    except ImportError:
        pytest.skip("scikit-image absent (photo de test)")
    d = tmp_path_factory.mktemp("visage")
    Image.fromarray(skdata.astronaut()).save(d / "astronaut.png")
    out = d / "visage.mp4"
    _ff("-f", "lavfi", "-i", "color=c=0x334455:s=1280x720:r=25:d=4", "-loop", "1", "-i", str(d / "astronaut.png"),
        "-f", "lavfi", "-i", "sine=f=200:d=4", "-filter_complex",
        "[1:v]scale=360:-2[a];[0:v][a]overlay=x='100+150*t':y=150:shortest=1,format=yuv420p[v]",
        "-map", "[v]", "-map", "2:a", "-c:v", "libx264", "-c:a", "aac", "-t", "4", str(out))
    return out
