import os
import subprocess

import pytest
from conftest import duration_of, needs_ffmpeg

from clap import detour, export, faces, media, project


def _pixel(path, t, x, y, W=640):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(path), "-frames:v", "1",
                          "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], capture_output=True, check=True).stdout
    i = (y * W + x) * 3
    return raw[i], raw[i + 1], raw[i + 2]


@pytest.fixture
def base(tmp_path):
    """Fond bleu 640×360 de 2 s (la piste Vidéo)."""
    from PIL import Image
    img = tmp_path / "bleu.png"
    Image.new("RGB", (640, 360), (0, 0, 255)).save(img)
    return img


def _project(base, overlay_path, **o):
    p = project.empty()
    p["media"] = [media.probe(str(base)), media.probe(str(overlay_path))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 2}]
    p["overlays"] = [{"id": "o", "media": p["media"][1]["id"], "start": 0.5, "in": 0, "out": 1.5,
                      "x": 0.5, "y": 0.5, "scale": 0.5, **o}]
    return p


def _export(p, tmp_path, name="sortie.mp4"):
    out = tmp_path / name
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    return out


@needs_ffmpeg
def test_png_transparent_superpose(base, tmp_path):
    from PIL import Image, ImageDraw
    png = tmp_path / "rond.png"
    im = Image.new("RGBA", (200, 200), (0, 0, 0, 0))
    ImageDraw.Draw(im).ellipse((50, 50, 150, 150), fill=(255, 0, 0, 255))
    im.save(png)
    out = _export(_project(base, png), tmp_path)
    assert duration_of(out) == pytest.approx(2, abs=0.1)
    r, g, b = _pixel(out, 1.0, 320, 180)      # centre : le rond rouge
    assert r > 180 and b < 80
    r, g, b = _pixel(out, 1.0, 320 - 140, 180 - 70)  # coin de l'image superposée : transparent → bleu
    assert b > 180 and r < 80
    r, g, b = _pixel(out, 0.2, 320, 180)      # avant son début : rien par-dessus
    assert b > 180 and r < 80


@needs_ffmpeg
def test_fond_de_couleur_retire(base, tmp_path):
    from PIL import Image, ImageDraw
    vert = tmp_path / "vert.png"
    im = Image.new("RGB", (200, 200), (0, 255, 0))
    ImageDraw.Draw(im).rectangle((70, 70, 130, 130), fill=(255, 0, 0))
    im.save(vert)
    info = media.probe(str(vert))
    assert detour.pick_color(info) == "#00ff00"  # la pipette trouve le vert des bords
    out = _export(_project(base, vert, bg={"mode": "couleur", "color": "#00ff00", "sim": 0.3, "blend": 0.05},
                           opacity=1.0), tmp_path)
    r, g, b = _pixel(out, 1.0, 320, 180)
    assert r > 180 and g < 90                 # le carré rouge reste
    r, g, b = _pixel(out, 1.0, 320 - 120, 180 - 120 + 60)
    assert b > 180 and g < 90                 # le vert est devenu transparent : on voit le bleu


@needs_ffmpeg
def test_opacite_et_son(samples, base, tmp_path):
    from PIL import Image
    rouge = tmp_path / "rouge.png"
    Image.new("RGB", (100, 100), (255, 0, 0)).save(rouge)
    out = _export(_project(base, rouge, opacity=0.5), tmp_path)
    r, g, b = _pixel(out, 1.0, 320, 180)
    assert 90 < r < 170 and 90 < b < 170      # moitié rouge, moitié bleu
    # Vidéo superposée avec son : il est mixé.
    p = _project(base, samples / "clip.mp4", volume=1.0)
    out = _export(p, tmp_path, "son.mp4")
    r = subprocess.run(["ffmpeg", "-ss", "0.6", "-t", "0.8", "-i", str(out), "-af", "volumedetect", "-f", "null", "-"],
                       capture_output=True, text=True)
    assert float(r.stderr.split("mean_volume:")[1].split("dB")[0]) > -40


@needs_ffmpeg
def test_fond_retire_par_ia(base, face_video, tmp_path):
    if not os.environ.get("CLAP_FACE_VIDEO"):
        try:
            faces._import_cv2(install=False)
        except faces.FaceError:
            pytest.skip("OpenCV absent")
    from PIL import Image
    from skimage import data as skdata
    photo = tmp_path / "astronaute.png"
    Image.fromarray(skdata.astronaut()).save(photo)
    info = media.probe(str(photo))
    try:
        prev = detour.make_preview(info, {"mode": "ia"}, lambda s, f, t: None)
    except faces.FaceError as e:
        pytest.skip(str(e))
    al = Image.open(prev).getchannel("A")
    assert al.getpixel((5, 5)) < 30 and al.getpixel((256, 150)) > 220  # coin transparent, visage gardé
    out = _export(_project(base, photo, bg={"mode": "ia"}, scale=0.5625), tmp_path)
    # 0.5625 × 640 = 360 px : l'image superposée occupe toute la hauteur, centrée.
    r, g, b = _pixel(out, 1.0, 320 - 175, 8)    # coin haut gauche de la photo : fond retiré → bleu
    assert b > 180 and r < 90
    r, g, b = _pixel(out, 1.0, 320 - 30, 120)   # visage : gardé (pas bleu)
    assert not (b > 180 and r < 90)
