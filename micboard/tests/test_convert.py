from pathlib import Path

import numpy as np
import pytest
import soundfile as sf

from micboard import convert

av = pytest.importorskip("av")


def make_video(path: Path, seconds: float = 1.0, audio: bool = True, title: str = "") -> Path:
    """Petite vidéo MP4 (image MPEG-4 + son AAC à 440 Hz), fabriquée sans outil externe."""
    path.parent.mkdir(parents=True, exist_ok=True)
    with av.open(str(path), "w") as c:
        if title:
            c.metadata["title"] = title
        v = c.add_stream("mpeg4", rate=10)
        v.width, v.height, v.pix_fmt = 64, 48, "yuv420p"
        a = None
        if audio:
            a = c.add_stream("aac", rate=44100)
            a.layout = "stereo"
        n_frames = int(seconds * 10)
        for i in range(n_frames):
            img = np.full((48, 64, 3), (i * 20) % 255, dtype=np.uint8)
            for packet in v.encode(av.VideoFrame.from_ndarray(img, format="rgb24")):
                c.mux(packet)
        for packet in v.encode():
            c.mux(packet)
        if a is not None:
            t = np.arange(int(44100 * seconds)) / 44100
            tone = (np.sin(2 * np.pi * 440 * t) * 0.5).astype(np.float32)
            pts = 0
            for start in range(0, len(tone), 1024):
                chunk = tone[start:start + 1024]
                frame = av.AudioFrame.from_ndarray(np.vstack([chunk, chunk]), format="fltp", layout="stereo")
                frame.sample_rate, frame.pts = 44100, pts
                pts += len(chunk)
                for packet in a.encode(frame):
                    c.mux(packet)
            for packet in a.encode():
                c.mux(packet)
    return path


def dominant_freq(path: Path) -> float:
    data, rate = sf.read(str(path), dtype="float32", always_2d=True)
    mono = data.mean(axis=1)
    spectrum = np.abs(np.fft.rfft(mono))
    return np.fft.rfftfreq(len(mono), 1 / rate)[spectrum.argmax()]


@pytest.mark.parametrize("fmt", ["mp3", "ogg", "flac", "wav"])
def test_video_to_audio(tmp_path, fmt):
    video = make_video(tmp_path / "clip.mp4", 1.0, title="Mon clip")
    seen = []
    out = convert.extract_audio(video, convert.output_path(video, tmp_path / "out", fmt), fmt, seen.append)
    assert out.suffix == convert.FORMATS[fmt][2] and out.exists()
    info = sf.info(str(out))
    assert info.channels == 2 and 0.9 < info.duration < 1.2
    assert abs(dominant_freq(out) - 440) < 5  # c'est bien le son de la vidéo
    assert seen[-1] == 1.0
    assert not list((tmp_path / "out").glob("*.part"))


def test_errors(tmp_path):
    silent = make_video(tmp_path / "muet.mp4", 0.5, audio=False)
    with pytest.raises(convert.ConvertError, match="pas de piste audio"):
        convert.extract_audio(silent, tmp_path / "muet.mp3")
    junk = tmp_path / "faux.mp4"
    junk.write_bytes(b"pas une video")
    with pytest.raises(convert.ConvertError):
        convert.extract_audio(junk, tmp_path / "faux.mp3")
    assert not (tmp_path / "faux.mp3").exists()


def test_helpers(tmp_path):
    assert convert.is_convertible("a.MP4") and convert.is_convertible("b.m4a")
    assert not convert.is_convertible("c.wav") and not convert.is_convertible("d.txt")
    (tmp_path / "clip.mp3").write_bytes(b"x")
    assert convert.output_path("C:/x/clip.mp4", tmp_path).name == "clip (2).mp3"


def wait_job(a, job, timeout=20):
    import time
    for _ in range(int(timeout / 0.05)):
        st = a.media_poll(job)
        if st["done"]:
            return st
        time.sleep(0.05)
    raise AssertionError("tâche d'import trop longue")


def test_import_media(tmp_path, monkeypatch):
    from test_search_api import make_api, touch_wav
    a, root = make_api(tmp_path, monkeypatch)
    video = make_video(tmp_path / "src" / "Mon clip.mp4", 0.6)
    son = touch_wav(tmp_path / "src" / "son.wav")
    (tmp_path / "src" / "notes.txt").write_text("x")
    job = a.import_media([str(video), str(son), str(tmp_path / "src" / "notes.txt")], "Mes sons")["job"]
    st = wait_job(a, job)
    assert st["added"] == 2 and st["converted"] == 1 and len(st["errors"]) == 1 and st["progress"] == 1
    assert (root / "Mes sons" / "Mon clip.mp3").exists() and (root / "Mes sons" / "son.wav").exists()
    assert a.search("clip")["results"][0]["file"] == "Mon clip.mp3"  # bibliothèque relue

    a.set_convert_format("wav")
    st = wait_job(a, a.import_media([str(video)], "Mes sons")["job"])
    assert (root / "Mes sons" / "Mon clip.wav").exists() and a.devices()["convert_format"] == "wav"


def test_import_folder_converts_videos_in_place(tmp_path, monkeypatch):
    from test_search_api import make_api, touch_wav
    a, root = make_api(tmp_path, monkeypatch)
    src = tmp_path / "Pack"
    touch_wav(src / "intro.wav")
    make_video(src / "Clips" / "Drôle" / "chute.mp4", 0.5)
    r = a.import_folder_path(str(src), "Mes sons")
    assert r["added"] == 1 and r["to_convert"] == 1 and r["rel"] == "Mes sons/Pack"
    wait_job(a, r["job"])
    assert (root / "Mes sons" / "Pack" / "Clips" / "Drôle" / "chute.mp3").exists()
