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

    def mean_db(af):
        r = subprocess.run(["ffmpeg", "-i", str(out), "-af", af + "volumedetect", "-f", "null", "-"],
                           capture_output=True, text=True)
        return float(r.stderr.split("mean_volume:")[1].split("dB")[0])
    # Audible, y compris sur de petits haut-parleurs (pas seulement des basses très graves).
    assert mean_db("") > -28
    assert mean_db("highpass=f=200,lowpass=f=2000,") > -34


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


def test_bandeau_reste_dans_l_image():
    width = lambda t, size: 0.6 * size * len(t)
    for W, H in ((1280, 720), (1920, 1080), (720, 1280)):
        L = export.bandeau_layout("Un titre vraiment très long pour un bandeau de journal télévisé du soir",
                                  "Fait divers", W, H, width=width)
        assert L["left"] + L["t_w"] <= W * 0.96
        assert L["k_top"] >= 0 and L["t_top"] + L["t_h"] <= H
        assert L["kicker"] == "FAIT DIVERS" and L["k_w"] < L["t_w"] + W
        assert L["title"] == L["title"].upper()
    assert export.bandeau_layout("Titre", "", 1280, 720, width=width)["k_h"] == 0  # sans étiquette


@needs_ffmpeg
def test_image_figee_floutee_et_bandeau(face_video, tmp_path):
    """Mode fun : l'image figée garde le flou du visage, et le bandeau s'exporte."""
    from clap import faces
    if not os.environ.get("CLAP_FACE_VIDEO"):
        try:
            faces._import_cv2(install=False)
        except faces.FaceError:
            pytest.skip("OpenCV absent")
    info = media.probe(str(face_video))
    tr = faces.analyse(info, lambda s, f, t: None)["tracks"][0]
    p = project.empty()
    p["media"] = [info]
    blur = {"tracks": [tr], "margin": 0.35}
    p["clips"] = [{"id": "f", "media": info["id"], "in": 2.0, "freeze": True, "hold": 3, "fx": "sordide", "blur": blur},
                  {"id": "c", "media": info["id"], "in": 0, "out": 4, "blur": blur}]
    p["texts"] = [{"id": "b", "kind": "bandeau", "text": "Drame à la plage", "kicker": "Fait divers", "start": 0.2, "end": 2.8}]
    out = tmp_path / "fun.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr

    def gray(t, x, y, w, h):
        r = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1",
                            "-vf", f"crop={w}:{h}:{x}:{y},format=gray", "-f", "rawvideo", "-"],
                           capture_output=True, check=True)
        return r.stdout
    # Visage de l'image figée (au début, avant le zoom) : flou = peu de détails.
    b = faces.box_at(tr["samples"], 2.0)
    face = gray(0.1, int(b[0] * 1280), int(b[1] * 720), int(b[2] * 1280), int(b[3] * 720))
    detail = sum(abs(face[i] - face[i + 1]) for i in range(len(face) - 1)) / len(face)
    assert detail < 6, detail
    # Bandeau : barre blanche en bas à gauche, étiquette rouge au-dessus.
    L = export.bandeau_layout("Drame à la plage", "Fait divers", 1280, 720, export.default_font())
    bar = gray(1.0, L["left"] + L["t_w"] - 6, L["t_top"] + 2, 4, 4)
    assert min(bar) > 200  # blanc
    rgb = subprocess.run(["ffmpeg", "-v", "error", "-ss", "1.0", "-i", str(out), "-frames:v", "1", "-vf",
                          f"crop=2:2:{L['left'] + L['k_w'] - 4}:{L['k_top'] + 2}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                         capture_output=True, check=True).stdout
    assert rgb[0] > 150 and rgb[1] < 80 and rgb[2] < 80  # rouge


@needs_ffmpeg
def test_voix_en_ligne_simulee(tmp_path, monkeypatch):
    """Voix Edge (en ligne) : simulée ici, la vraie est testée sur la CI Windows."""
    import types

    class Communicate:
        def __init__(self, text, voice, rate=None, pitch=None):
            assert voice == "fr-FR-HenriNeural" and rate == fun.EDGE_RATE and text.endswith(".")
            self.text = text

        async def save(self, path):
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "sine=f=150:d=2.5", path], check=True)
    monkeypatch.setitem(sys.modules, "edge_tts", types.SimpleNamespace(Communicate=Communicate))
    out = tmp_path / "voix.wav"
    assert fun.synthesize("Bonjour à tous", "henri", out) == pytest.approx(2.8, abs=0.15)

    class Panne(Communicate):
        async def save(self, path):
            raise OSError("pas de réseau")
    monkeypatch.setitem(sys.modules, "edge_tts", types.SimpleNamespace(Communicate=Panne))
    with pytest.raises(fun.FunError, match="hors ligne"):
        fun.synthesize("Bonjour", "henri", tmp_path / "x.wav")


@pytest.mark.skipif(not os.environ.get("CLAP_REAL_PIPER"), reason="vraie voix en ligne : seulement sur la CI")
@pytest.mark.parametrize("voice", ["henri", "vivienne"])
def test_vraie_voix_naturelle_en_ligne(tmp_path, voice):
    out = tmp_path / "voix.wav"
    d = fun.synthesize("Ce jour-là, rien ne laissait présager le drame.", voice, out)
    assert d > 2
    r = subprocess.run(["ffmpeg", "-i", str(out), "-af", "volumedetect", "-f", "null", "-"],
                       capture_output=True, text=True)
    assert float(r.stderr.split("mean_volume:")[1].split("dB")[0]) > -35


@needs_ffmpeg
@pytest.mark.parametrize("genre", ["docu", "trailer", "pub", "asuivre"])
def test_musiques_des_genres(tmp_path, genre):
    out = tmp_path / f"{genre}.wav"
    fun.make_music(genre, 6, out)
    assert duration_of(out) == pytest.approx(6, abs=0.1)
    r = subprocess.run(["ffmpeg", "-i", str(out), "-af", "highpass=f=200,lowpass=f=3000,volumedetect", "-f", "null", "-"],
                       capture_output=True, text=True)
    assert float(r.stderr.split("mean_volume:")[1].split("dB")[0]) > -34  # audible sur un petit haut-parleur


@needs_ffmpeg
@pytest.mark.parametrize("fx,style", [("docu", "docu"), ("trailer", "jt"), ("pub", "pub"), ("asuivre", "asuivre")])
def test_export_des_genres(samples, tmp_path, fx, style):
    p = project.empty()
    p["media"] = [media.probe(str(samples / "clip.mp4"))]
    v = p["media"][0]["id"]
    p["clips"] = [{"id": "f", "media": v, "in": 1.0, "freeze": True, "hold": 2, "fx": fx},
                  {"id": "c", "media": v, "in": 0, "out": 1}]
    p["texts"] = [{"id": "b", "kind": "bandeau", "style": style, "text": "Titre", "kicker": "Étiquette", "start": 0.2, "end": 1.8}]
    out = tmp_path / f"{fx}.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    assert duration_of(out) == pytest.approx(3, abs=0.15)
    if fx == "trailer":  # bandes noires cinémascope en haut et en bas
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", "1", "-i", str(out), "-frames:v", "1", "-vf",
                              "format=gray", "-f", "rawvideo", "-"], capture_output=True, check=True).stdout
        w = 320
        assert max(raw[5 * w:6 * w]) < 30 and max(raw[-6 * w:-5 * w]) < 30


@needs_ffmpeg
def test_bruit_de_disque_raye(tmp_path):
    out = tmp_path / "scratch.wav"
    fun.make_music("scratch", 99, out)  # durée fixe : le bruit est court
    assert duration_of(out) == pytest.approx(1.2, abs=0.05)
    r = subprocess.run(["ffmpeg", "-i", str(out), "-af", "atrim=0:0.5,volumedetect", "-f", "null", "-"],
                       capture_output=True, text=True)
    assert float(r.stderr.split("mean_volume:")[1].split("dB")[0]) > -25  # fort pendant le scratch
    assert "scratch" in fun.GENRES and "scratch" in export.FX
