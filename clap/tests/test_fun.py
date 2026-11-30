import os
import stat
import subprocess
import sys
import time

import pytest
from conftest import duration_of, needs_ffmpeg

from clap import export, fun, media, project


def test_texte_lu():
    assert fun.clean_text("  Ce jour-là,\n rien ne   laissait présager le drame ") == \
        "Ce jour-là, rien ne laissait présager le drame."
    assert fun.clean_text("Glaçant !") == "Glaçant !"
    assert fun.clean_text("   ") == ""


def test_choix_de_piper_windows():
    rels = [{"assets": [{"name": "piper_linux_x86_64.tar.gz", "browser_download_url": "linux"}]},
            {"assets": [{"name": "piper_windows_amd64.zip", "browser_download_url": "win"}]}]
    assert fun.pick_piper_url(rels) == "win"
    assert fun.pick_piper_url([]) is None


def test_effet_sordide():
    assert export.fx_filter(None, 640, 360, 25, 4) == ""
    f = export.fx_filter("sordide", 640, 360, 25, 4)
    assert "saturation=0.12" in f and "zoompan" in f and "s=640x360" in f and f.endswith(",")


def test_duree_d_une_image_figee():
    m = {"id": "v", "kind": "video", "duration": 10}
    assert project.clip_length({"media": "v", "freeze": True, "hold": 6.5, "in": 2}, m) == 6.5


@needs_ffmpeg
def test_ambiance(tmp_path):
    out = tmp_path / "ambiance.wav"
    fun.make_ambiance(5, out)
    assert duration_of(out) == pytest.approx(5, abs=0.1)


@needs_ffmpeg
def test_export_reportage(samples, tmp_path):
    """Image figée « sordide » (4 s, sans son) puis la vidéo, avec voix et ambiance par-dessus."""
    amb = tmp_path / "amb.wav"
    fun.make_ambiance(4, amb)
    p = project.empty()
    p["media"] = [media.probe(str(samples / "clip.mp4")), media.probe(str(amb))]
    v, a = p["media"][0]["id"], p["media"][1]["id"]
    p["clips"] = [{"id": "f", "media": v, "in": 1.0, "freeze": True, "hold": 4, "fx": "sordide"},
                  {"id": "c", "media": v, "in": 0, "out": 3}]
    p["music"] = [{"id": "m", "media": a, "start": 0, "in": 0, "out": 4, "volume": 0.5}]
    p["texts"] = [{"id": "t", "text": "FAIT DIVERS", "start": 0.4, "end": 3.8, "size": 5, "x": 0.06, "y": 0.9}]
    out = tmp_path / "reportage.mp4"
    args, total = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    assert total == pytest.approx(7)
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    assert duration_of(out) == pytest.approx(7, abs=0.15)

    def sat(t):  # saturation moyenne d'une image (0 = noir et blanc)
        r = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1",
                            "-vf", "signalstats,metadata=print:key=lavfi.signalstats.SATAVG:file=-",
                            "-f", "null", "-"], capture_output=True, text=True, check=True)
        return float(r.stdout.strip().split("=")[-1])
    assert sat(2.0) < 0.25 * sat(5.5)  # figée presque en noir et blanc, puis la vidéo en couleurs


FAKE_PIPER = r'''#!{python}
import subprocess, sys
a = sys.argv
out = a[a.index("--output_file") + 1]
assert "--model" in a and "--length_scale" in a
text = sys.stdin.buffer.read().decode("utf-8")
assert "drame" in text
d = max(1.0, len(text) / 15)
subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", f"sine=f=180:d={d}", "-ar", "22050", out], check=True)
'''


@needs_ffmpeg
@pytest.mark.skipif(os.name == "nt", reason="faux Piper : script Unix")
def test_generation_avec_un_faux_piper(tmp_path, monkeypatch):
    fake = tmp_path / "piper"
    fake.write_text(FAKE_PIPER.replace("{python}", sys.executable))
    fake.chmod(fake.stat().st_mode | stat.S_IEXEC)
    monkeypatch.setenv("CLAP_PIPER", str(fake))
    m = fun.model_path("homme")
    m.write_bytes(b"faux")
    (m.parent / (m.name + ".json")).write_text("{}")
    events = []
    lib = media.Library()
    g = fun.Generator(lambda e, d: events.append(d), lib)
    g.start("Ce jour-là, rien ne laissait présager le drame", "homme", ambiance=True)
    for _ in range(300):
        if events and events[-1]["state"] in ("done", "error", "cancelled"):
            break
        time.sleep(0.05)
    assert events[-1]["state"] == "done", events[-1]
    res = events[-1]
    assert res["duration"] > 2
    assert res["voice"]["kind"] == "audio" and res["ambiance"]["duration"] > res["duration"]


@pytest.mark.skipif(not os.environ.get("CLAP_REAL_PIPER"), reason="vraie voix : seulement sur la CI Windows")
def test_vraie_voix_de_reportage(tmp_path):
    events = []
    g = fun.Generator(lambda e, d: events.append(d), media.Library())
    g.start("Bonjour. Ce jour-là, rien ne laissait présager le drame.", "homme", ambiance=False)
    for _ in range(3000):
        if events and events[-1]["state"] in ("done", "error", "cancelled"):
            break
        time.sleep(0.1)
    assert events[-1]["state"] == "done", events[-1]
    path = events[-1]["voice"]["path"]
    assert events[-1]["duration"] > 2
    r = subprocess.run(["ffmpeg", "-i", path, "-af", "volumedetect", "-f", "null", "-"],
                       capture_output=True, text=True)
    mean = float(r.stderr.split("mean_volume:")[1].split("dB")[0])
    assert mean > -35, mean  # la voix est bien là (pas du silence)
