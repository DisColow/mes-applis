import time

import pytest
from conftest import duration_of, needs_ffmpeg, streams_of

from clap import export, media, project


def make_project(samples, *names):
    p = project.empty()
    for n in names:
        p["media"].append(media.probe(str(samples / n)))
    return p


def by_name(p, name):
    return next(m for m in p["media"] if m["name"] == name)["id"]


def test_taille_de_sortie():
    p = {"media": [{"id": "a", "kind": "video", "width": 1920, "height": 1080}], "clips": [{"media": "a"}]}
    assert export.output_size(p, "source") == (1920, 1080)
    assert export.output_size(p, "720") == (1280, 720)
    p["media"][0].update(width=1080, height=1920)
    assert export.output_size(p, "720") == (720, 1280)  # 720p en portrait : le petit côté
    assert export.output_size(p, "source") == (1080, 1920)
    p["canvas"] = {"w": 1080, "h": 1080}
    assert export.output_size(p, "720") == (720, 720)
    del p["canvas"]
    p["media"][0].update(width=7680, height=4320)
    assert export.output_size(p, "source") == (3840, 2160)


def test_remplissage():
    assert "pad=" in export.fit_filter(None, 640, 360)
    assert "crop=640:360" in export.fit_filter("remplir", 640, 360)
    assert export.fit_filter("etirer", 640, 360).startswith("scale=640:360:")


def test_volume_des_pistes():
    p = {"tracks": {"video": {"volume": 0.5}, "music": {"volume": 1.5, "mute": True}}}
    assert export.track_volume(p, "video") == 0.5
    assert export.track_volume(p, "music") == 0
    assert export.track_volume({}, "music") == 1


def test_atempo_hors_limites():
    assert export._atempo(1) == ""
    assert export._atempo(4) == "atempo=2.0,atempo=2.0000"
    assert export._atempo(0.25).startswith("atempo=0.5,")


def test_erreurs():
    with pytest.raises(export.ExportError):
        export.build_command(project.empty(), "x.mp4")
    with pytest.raises(export.ExportError):
        export.build_command(project.empty(), "x.mp3", kind="audio", fmt="mp3")
    with pytest.raises(export.ExportError):
        export.build_command(project.empty(), "x.avi", kind="video", fmt="avi")


def test_chemin_pour_filtre():
    assert export._esc_path("C:\\Users\\Léa\\l'été.txt") == "'C\\:/Users/Léa/l\\'été.txt'"


def run(args):
    import subprocess
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr


@needs_ffmpeg
def test_export_video_complet(samples, tmp_path):
    p = make_project(samples, "clip.mp4", "muet.mp4", "photo.png", "musique.mp3", "ancien.avi")
    p["clips"] = [
        {"id": "1", "media": by_name(p, "clip.mp4"), "in": 0.5, "out": 2.5, "speed": 1, "volume": 1.5, "fade_in": 0.5},
        {"id": "2", "media": by_name(p, "photo.png"), "in": 0, "out": 1.5, "fade_out": 0.5},
        {"id": "3", "media": by_name(p, "muet.mp4"), "in": 0, "out": 2, "speed": 2},
        {"id": "4", "media": by_name(p, "ancien.avi"), "in": 0, "out": 1, "mute": True},
    ]
    p["music"] = [{"id": "m", "media": by_name(p, "musique.mp3"), "start": 1, "in": 0, "out": 5, "volume": 0.5,
                   "fade_in": 1, "fade_out": 1}]
    p["texts"] = [{"id": "t", "text": "Bonjour : l'été !\n2e ligne", "start": 0, "end": 2, "size": 10, "x": 0.5,
                   "y": 0.9, "color": "#ffcc00", "box": True},
                  {"id": "u", "text": "sans fond", "start": 1, "end": 3, "box": False}]
    p["clips"][2]["fit"] = "remplir"
    p["clips"][1]["fit"] = "etirer"
    p["tracks"] = {"video": {"volume": 0.8}, "music": {"volume": 0.5}}
    out = tmp_path / "sortie.mp4"
    args, total = export.build_command(p, str(out), kind="video", fmt="mp4", resolution="240",
                                       quality="rapide", workdir=str(tmp_path / "w"))
    assert total == pytest.approx(2 + 1.5 + 1 + 1)
    run(args)
    assert duration_of(out) == pytest.approx(total, abs=0.15)
    st = streams_of(out)
    assert ["video", "320", "240"] in st and ["audio"] in [s[:1] for s in st]


@needs_ffmpeg
@pytest.mark.parametrize("fmt", ["mp3", "wav", "m4a", "flac"])
def test_export_audio(samples, tmp_path, fmt):
    p = make_project(samples, "clip.mp4", "musique.mp3", "photo.png")
    p["clips"] = [{"id": "1", "media": by_name(p, "clip.mp4"), "in": 0, "out": 3},
                  {"id": "2", "media": by_name(p, "photo.png"), "out": 1}]
    # La musique dépasse la fin de la vidéo : en audio seul, on garde tout.
    p["music"] = [{"id": "m", "media": by_name(p, "musique.mp3"), "start": 2, "in": 0, "out": 5}]
    out = tmp_path / f"son.{fmt}"
    args, total = export.build_command(p, str(out), kind="audio", fmt=fmt)
    assert total == pytest.approx(7)
    run(args)
    assert duration_of(out) == pytest.approx(7, abs=0.15)
    assert [s[0] for s in streams_of(out)] == ["audio"]


@needs_ffmpeg
def test_export_audio_sans_video(samples, tmp_path):
    p = make_project(samples, "musique.mp3")
    p["music"] = [{"id": "m", "media": p["media"][0]["id"], "start": 1, "in": 1, "out": 3}]
    out = tmp_path / "son.mp3"
    args, total = export.build_command(p, str(out), kind="audio", fmt="mp3")
    run(args)
    assert duration_of(out) == pytest.approx(3, abs=0.15)


@needs_ffmpeg
@pytest.mark.parametrize("fmt", ["webm", "mkv"])
def test_autres_formats_video(samples, tmp_path, fmt):
    p = make_project(samples, "clip.mp4")
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 1}]
    out = tmp_path / f"v.{fmt}"
    args, _ = export.build_command(p, str(out), fmt=fmt, quality="rapide")
    run(args)
    assert duration_of(out) == pytest.approx(1, abs=0.15)


@needs_ffmpeg
def test_exporter_avec_progression_et_annulation(samples, tmp_path):
    events = []
    ex = export.Exporter(lambda e, d: events.append(d))
    p = make_project(samples, "clip.mp4")
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 3}]
    out = tmp_path / "ok.mp4"
    ex.start(p, str(out), kind="video", fmt="mp4", quality="rapide")
    with pytest.raises(export.ExportError):
        ex.start(p, str(out))  # un seul export à la fois
    for _ in range(300):
        if events and events[-1]["state"] in ("done", "error"):
            break
        time.sleep(0.05)
    assert events[-1]["state"] == "done", events[-1]
    assert out.exists() and not ex.busy


def test_texte_coupe_pour_tenir_dans_l_image():
    width = lambda t, size: 0.6 * size * len(t)  # police « à chasse fixe » pour le test
    long = "Aujourd'hui on part à la plage puis en randonnée dans la montagne avec toute la famille"
    text, size = export.fit_text(long, 60, 720, 1280, boxed=True, width=width)  # portrait
    pad = export.text_pad(size, True)
    assert size == 60  # assez de place en hauteur : on coupe en lignes sans réduire
    assert len(text.split("\n")) > 2
    assert all(width(line, size) <= 720 * export.TEXT_MAX_W - 2 * pad for line in text.split("\n"))
    assert text.replace("\n", " ") == long


def test_mot_trop_long_reduit_la_taille():
    width = lambda t, size: 0.6 * size * len(t)
    text, size = export.fit_text("ANTICONSTITUTIONNELLEMENT", 200, 720, 1280, boxed=False, width=width)
    assert "\n" not in text and size < 200
    assert width(text, size) <= 720 * export.TEXT_MAX_W
    # Trop de lignes pour la hauteur : la taille baisse aussi.
    text, size = export.fit_text(" ".join(["mot"] * 400), 100, 1920, 1080, width=width)
    assert len(text.split("\n")) * size * 1.2 <= 1080 * export.TEXT_MAX_H


@needs_ffmpeg
def test_sous_titre_reste_dans_une_video_portrait(samples, tmp_path):
    """Un long texte, collé au bord droit, en 9:16 : rien ne déborde de l'image."""
    p = make_project(samples, "photo.png")
    p["canvas"] = {"w": 360, "h": 640}
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 1}]
    p["texts"] = [{"id": "t", "text": "Un très long sous-titre qui ne tiendrait jamais sur une seule ligne",
                   "start": 0, "end": 1, "size": 6, "x": 1.0, "y": 1.0, "color": "#ffffff", "box": True}]
    out = tmp_path / "portrait.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    run(args)
    import subprocess
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", "0.5", "-i", str(out), "-frames:v", "1",
                          "-f", "rawvideo", "-pix_fmt", "gray", "-"], capture_output=True, check=True).stdout
    w, h = 360, 640
    assert len(raw) == w * h
    white = lambda x, y: raw[y * w + x] > 200
    # Du texte blanc dans l'image, mais rien sur les 2 colonnes du bord droit ni la dernière ligne.
    assert sum(white(x, y) for y in range(h) for x in range(w)) > 200
    assert not any(white(x, y) for y in range(h) for x in (w - 1, w - 2))
    assert not any(white(x, h - 1) for x in range(w))


@needs_ffmpeg
def test_interligne_comme_dans_l_apercu(samples, tmp_path):
    """Deux lignes exportées : l'écart d'une ligne à l'autre vaut 1,2 × la taille (comme l'aperçu)."""
    _ff = lambda *a: subprocess.run(["ffmpeg", "-v", "error", "-y", *a], check=True)  # noqa: E731
    import subprocess
    noir = tmp_path / "noir.png"
    _ff("-f", "lavfi", "-i", "color=c=black:s=1280x720", "-frames:v", "1", str(noir))
    p = project.empty()
    p["media"] = [media.probe(str(noir))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 1}]
    p["texts"] = [{"id": "t", "text": "HHHH\nHHHH", "start": 0, "end": 1, "size": 10, "x": 0.5, "y": 0.5, "box": False}]
    out = tmp_path / "lignes.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    run(args)
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", "0.5", "-i", str(out), "-frames:v", "1",
                          "-f", "rawvideo", "-pix_fmt", "gray", "-"], capture_output=True, check=True).stdout
    rows = [any(raw[y * 1280 + x] > 128 for x in range(400, 880)) for y in range(720)]
    starts = [y for y in range(1, 720) if rows[y] and not rows[y - 1]]
    assert len(starts) == 2, starts
    size = 72  # 10 % de 720
    assert starts[1] - starts[0] == pytest.approx(1.2 * size, abs=4)


def test_reglages_camescope():
    assert export.cam_settings({}) is None
    assert export.cam_settings({"cam": {"on": False}}) is None
    c = export.cam_settings({"cam": {"on": True, "usure": 7}})
    assert c["usure"] == 1.0 and c["rec"] and c["date"] and c["son"]
    assert export.cam_date_text("1996-08-14") == "14 AOÛT 1996"
    assert export.cam_start_seconds("15:42") == 15 * 3600 + 42 * 60


@needs_ffmpeg
def test_effet_camescope(samples, tmp_path):
    """Effet caméscope : point REC rouge qui clignote, heure qui avance, son étouffé avec souffle."""
    import subprocess
    noir = tmp_path / "gris.png"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "color=c=gray:s=640x360", "-frames:v", "1", str(noir)], check=True)
    p = project.empty()
    p["media"] = [media.probe(str(noir))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 3}]
    p["cam"] = {"on": True, "jour": "1996-08-14", "heure": "15:42", "usure": 0.5}
    out = tmp_path / "cam.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    assert "lavfi" not in args  # absent du FFmpeg d'Android
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr[-2000:]
    assert abs(duration_of(out) - 3) < 0.2
    assert any(s[0] == "audio" for s in streams_of(out))

    def pixel(t):  # couleur au centre du point REC (marge 5,5 % de la hauteur)
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1",
                              "-vf", "crop=4:4:30:28", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                             capture_output=True, check=True).stdout
        return raw[0], raw[1], raw[2]
    r1, g1, _ = pixel(0.2)   # point allumé
    r2, g2, _ = pixel(0.8)   # point éteint
    assert r1 > 150 and g1 < 110, (r1, g1)
    assert r2 < 170 and abs(r2 - g2) < 40, (r2, g2)
    heure = (tmp_path / "w" / "cam_heure.txt").read_text(encoding="utf-8")
    assert heure == "%{pts:gmtime:56520:%H\\:%M\\:%S}"


def test_pas_de_lavfi():
    """Le FFmpeg d'Android n'a pas libavdevice : aucune entrée « -f lavfi » (sources dans le graphe)."""
    from pathlib import Path
    for f in Path(export.__file__).parent.glob("*.py"):
        assert '"-f", "lavfi"' not in f.read_text(encoding="utf-8"), f.name


def test_message_processus_tue():
    from clap import tools
    assert tools.killed_message("FFmpeg", 0) is None and tools.killed_message("FFmpeg", 1) is None
    assert "signal 9" in tools.killed_message("FFmpeg", -9)


def test_recadrage_calcul():
    m = {"width": 1920, "height": 1080}
    assert export.crop_box({}, m) is None
    assert export.crop_box({"crop": {"x": 0, "y": 0, "w": 1, "h": 1}}, m) is None
    assert export.crop_box({"crop": {"x": 0.5, "y": 0.25, "w": 0.5, "h": 0.5}}, m) == (960, 270, 960, 540)
    x, y, w, h = export.crop_box({"crop": {"x": 0.9, "y": 0.9, "w": 0.5, "h": 0.5}}, m)
    assert x + w <= 1920 and y + h <= 1080
    # au pixel près, même impair (la vidéo finale, elle, garde des dimensions paires)
    assert export.crop_box({"crop": {"x": 101 / 1920, "y": 7 / 1080, "w": 333 / 1920, "h": 201 / 1080}}, m) == (101, 7, 333, 201)
    p1 = {"media": [dict(m, id="a")], "clips": [{"id": "1", "media": "a", "crop": {"x": 0, "y": 0, "w": 333 / 1920, "h": 201 / 1080}}]}
    ow, oh = export.output_size(p1, "source")
    assert ow in (332, 334) and oh in (200, 202)
    p = {"media": [dict(m, id="a")], "clips": [{"id": "1", "media": "a", "crop": {"x": 0, "y": 0, "w": 0.3, "h": 1}}]}
    assert export.canvas_size(p) == (576.0, 1080.0)


@needs_ffmpeg
def test_recadrage_export(tmp_path):
    """Image moitié rouge, moitié bleue : recadrée sur la moitié droite, la vidéo est toute bleue."""
    import subprocess
    img = tmp_path / "deux.png"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-filter_complex",
                    "color=c=red:s=320x360[a];color=c=blue:s=320x360[b];[a][b]hstack,trim=end_frame=1",
                    "-frames:v", "1", str(img)], check=True)
    p = project.empty()
    p["media"] = [media.probe(str(img))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 1,
                   "crop": {"x": 0.5, "y": 0, "w": 0.5, "h": 1}}]
    p["overlays"] = [{"id": "o", "media": p["media"][0]["id"], "in": 0, "out": 1, "start": 0, "scale": 0.5,
                      "x": 0.5, "y": 0.5, "crop": {"x": 0, "y": 0, "w": 0.5, "h": 1}}]
    out = tmp_path / "recadre.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr[-2000:]
    assert [s for s in streams_of(out) if s[0] == "video"][0][1:] == ["320", "360"]

    def pixel(x, y):
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", "0.5", "-i", str(out), "-frames:v", "1",
                              "-vf", f"crop=2:2:{x}:{y}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                             capture_output=True, check=True).stdout
        return raw[0], raw[2]
    r1, b1 = pixel(10, 10)    # coin : le fond recadré (bleu)
    r2, b2 = pixel(159, 179)  # centre : la superposition recadrée (rouge)
    assert b1 > 180 and r1 < 60, (r1, b1)
    assert r2 > 180 and b2 < 60, (r2, b2)
