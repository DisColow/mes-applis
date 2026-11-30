import json
import os
import subprocess

import pytest
from conftest import duration_of, needs_ffmpeg, streams_of

from clap import export, faces, media, project


def test_suivi_de_deux_visages_qui_bougent():
    frames = []
    for i in range(10):
        t = i / 8
        frames.append((t, [(0.10 + 0.01 * i, 0.2, 0.1, 0.15, 0.9),     # A va à droite
                           (0.70 - 0.01 * i, 0.3, 0.08, 0.12, 0.85)]))  # B va à gauche
    tracks = faces.link(frames)
    assert len(tracks) == 2
    assert all(len(t["samples"]) == 10 for t in tracks)
    a = next(t for t in tracks if t["samples"][0][1] < 0.5)
    assert a["samples"][-1][1] == pytest.approx(0.19)


def test_visage_perdu_un_instant_reste_la_meme_piste():
    frames = [(0.0, [(0.3, 0.3, 0.1, 0.1, 0.9)]), (0.125, []), (0.25, []), (0.5, [(0.31, 0.3, 0.1, 0.1, 0.9)]),
              (3.0, [(0.32, 0.3, 0.1, 0.1, 0.7)])]  # 2,5 s plus tard : autre piste, isolée et peu sûre
    tracks = faces.link(frames)
    assert [len(t["samples"]) for t in tracks] == [2]
    frames[-1] = (3.0, [(0.32, 0.3, 0.1, 0.1, 0.95)])  # sûre : gardée (mieux vaut trop flouter)
    assert [len(t["samples"]) for t in faces.link(frames)] == [2, 1]


def test_fausse_detection_isolee_ignoree():
    frames = [(0.0, [(0.3, 0.3, 0.1, 0.1, 0.6)]), (0.125, [])]
    assert faces.link(frames) == []


def test_position_entre_deux_detections():
    s = [[0.0, 0.1, 0.1, 0.2, 0.2], [1.0, 0.3, 0.1, 0.2, 0.2], [5.0, 0.5, 0.5, 0.2, 0.2]]
    assert faces.box_at(s, 0.5)[0] == pytest.approx(0.2)
    assert faces.box_at(s, -0.2) == s[0][1:]          # un peu avant la 1re détection
    assert faces.box_at(s, -1) is None
    assert faces.box_at(s, 1.2) == s[1][1:]           # trou de 4 s : on garde un instant
    assert faces.box_at(s, 3.0) is None                # … puis plus rien
    assert faces.box_at(s, 4.9) == s[2][1:]
    assert faces.box_at(s, 5.6) is None


def test_choix_des_paquets_windows():
    files = [{"filename": "opencv_python_headless-5.1.0-cp37-abi3-macosx_13_0_arm64.whl", "url": "mac"},
             {"filename": "opencv_python_headless-5.1.0-cp37-abi3-win_amd64.whl", "url": "win"}]
    assert faces.pick_wheel(files, "opencv", "312") == "win"
    np_files = [{"filename": "numpy-2.5.3-cp311-cp311-win_amd64.whl", "url": "311"},
                {"filename": "numpy-2.5.3-cp312-cp312-win_amd64.whl", "url": "312"}]
    assert faces.pick_wheel(np_files, "numpy", "312") == "312"
    assert faces.pick_wheel(np_files, "numpy", "39") is None


def test_filtre_voix_robot():
    assert export.voice_filter(None) == "" and export.voice_filter("inconnue") == ""
    f = export.voice_filter("grave")
    assert "asetrate=48000*0.78" in f and "atempo" in f and "afftfilt" not in f  # compréhensible
    assert "afftfilt" in export.voice_filter("robot")  # anciens projets


def test_zones_floues_suivent_le_visage():
    tr = {"samples": [[0.0, 0.1, 0.1, 0.1, 0.1], [1.0, 0.5, 0.1, 0.1, 0.1]]}
    (cw, ch, pos), = export.blur_boxes([tr], 0.25, 1000, 500, t0=0.0, dur=1.0, still=False)
    assert cw == 150 and ch == 84
    xs = [x for _, x, _ in pos if x is not None]
    assert xs[0] < xs[-1] and xs[-1] - xs[0] == pytest.approx(400, abs=10)
    # Hors de la présence du visage : la zone disparaît.
    (_, _, late), = export.blur_boxes([tr], 0.25, 1000, 500, t0=2.0, dur=1.0, still=False)
    assert all(x is None for _, x, _ in late)


@needs_ffmpeg
def test_export_avec_voix_robot(samples, tmp_path):
    p = project.empty()
    p["media"] = [media.probe(str(samples / "clip.mp4")), media.probe(str(samples / "musique.mp3"))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 2, "voice": "aigu"}]
    p["music"] = [{"id": "m", "media": p["media"][1]["id"], "start": 0, "in": 0, "out": 2, "voice": "robot"}]
    out = tmp_path / "robot.mp3"
    args, _ = export.build_command(p, str(out), kind="audio", fmt="mp3")
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    assert duration_of(out) == pytest.approx(2, abs=0.15)
    # Aperçu : le même son, préparé à part.
    prev = media.make_voice(p["media"][0], "robot")
    assert prev and prev.exists()


def _cv2_available():
    try:
        faces._import_cv2(install=bool(os.environ.get("CLAP_FACE_VIDEO")))
        return True
    except faces.FaceError:
        return False


@needs_ffmpeg
def test_vrai_floutage_d_un_visage(face_video, tmp_path):
    """Détection réelle (OpenCV + YuNet), suivi, export flouté : le visage n'est plus net."""
    if not os.environ.get("CLAP_FACE_VIDEO") and not _cv2_available():
        pytest.skip("OpenCV absent")
    info = media.probe(str(face_video))
    res = faces.analyse(info, lambda s, f, t: None)
    assert len(res["tracks"]) == 1, res["tracks"]
    tr = res["tracks"][0]
    assert tr["thumb"].startswith("data:image/jpeg;base64,")
    assert tr["end"] - tr["start"] > 3  # suivi sur toute la vidéo
    assert tr["samples"][-1][1] > tr["samples"][0][1] + 0.3  # le visage a bien bougé vers la droite
    assert json.loads(faces.cache_path(info["id"]).read_text())["tracks"]

    p = project.empty()
    p["media"] = [info]
    p["clips"] = [{"id": "1", "media": info["id"], "in": 0.5, "out": 3.5,
                   "blur": {"tracks": [tr], "margin": 0.35}, "voice": "robot"}]
    out = tmp_path / "anonyme.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    assert {s[0] for s in streams_of(out)} == {"video", "audio"}

    # Netteté du visage avant / après : énergie des détails dans la zone du visage.
    def detail(path, t, box):
        x, y, w, h = box
        r = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(path), "-frames:v", "1",
                            "-vf", f"crop={w}:{h}:{x}:{y},format=gray", "-f", "rawvideo", "-"],
                           capture_output=True, check=True)
        px = r.stdout
        return sum(abs(px[i] - px[i + 1]) for i in range(0, len(px) - 1)) / len(px)

    src_t = 2.0  # instant dans la source ; dans l'export : 2,0 - 0,5
    b = faces.box_at(tr["samples"], src_t)
    box = (int(b[0] * 1280), int(b[1] * 720), int(b[2] * 1280), int(b[3] * 720))
    sharp = detail(face_video, src_t, box)
    blurred = detail(out, src_t - 0.5, box)
    assert blurred < sharp * 0.4, (sharp, blurred)


def test_autotest_de_l_exe(face_video, tmp_path):
    if not os.environ.get("CLAP_FACE_VIDEO") and not _cv2_available():
        pytest.skip("OpenCV absent")
    from clap import selftest
    out = tmp_path / "res.json"
    code = selftest.run(str(face_video), str(out))
    res = json.loads(out.read_text())
    assert code == 0, res


@needs_ffmpeg
def test_flou_suit_le_fondu(face_video, tmp_path):
    """Fondu depuis le noir et vers le noir : l'ovale flou s'estompe avec l'image."""
    if not os.environ.get("CLAP_FACE_VIDEO") and not _cv2_available():
        pytest.skip("OpenCV absent")
    info = media.probe(str(face_video))
    tr = faces.analyse(info, lambda s, f, t: None)["tracks"][0]
    p = project.empty()
    p["media"] = [info]
    p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": 4, "fade_in": 1.5, "fade_out": 1.5,
                   "blur": {"tracks": [tr], "margin": 0.35}}]
    out = tmp_path / "fondu.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    assert subprocess.run(args, capture_output=True).returncode == 0

    def mean_face(t):
        b = faces.box_at(tr["samples"], t)
        x, y, w, h = int(b[0] * 1280), int(b[1] * 720), int(b[2] * 1280), int(b[3] * 720)
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1", "-vf",
                              f"crop={w}:{h}:{x}:{y},format=gray", "-f", "rawvideo", "-"],
                             capture_output=True, check=True).stdout
        return sum(raw) / len(raw)
    assert mean_face(0.05) < 0.15 * mean_face(2.0)   # début du fondu : presque noir, flou compris
    assert mean_face(3.85) < 0.2 * mean_face(2.0)    # fin du fondu vers le noir


def test_trajet_du_cadre_lisse():
    # Un visage qui va de gauche à droite en 4 s, puis disparaît : le cadre le suit, sans à-coup.
    tr = {"samples": [[i / 8, 0.1 + 0.15 * i / 8, 0.3, 0.1, 0.15] for i in range(33)]}
    path = faces.follow_path([tr], 6.0)
    xs = [p[1] for p in path]
    assert xs[0] < 0.3 and 0.6 < xs[int(4 / faces.FOLLOW_STEP)] < 0.8
    assert all(b >= a - 1e-6 for a, b in zip(xs, xs[1:]))  # toujours dans le même sens
    assert xs[-1] == pytest.approx(xs[int(4.5 / faces.FOLLOW_STEP)], abs=0.02)  # garde la position
    assert faces.follow_at(path, 2.0)[0] == pytest.approx(0.1 + 0.15 * 2 + 0.05, abs=0.06)
    assert faces.follow_path([], 3) == []


@needs_ffmpeg
def test_recadrage_portrait_qui_suit_le_visage(face_video, tmp_path):
    """Vidéo paysage → portrait 9:16 : le visage reste au centre alors qu'il traverse l'image."""
    if not os.environ.get("CLAP_FACE_VIDEO") and not _cv2_available():
        pytest.skip("OpenCV absent")
    info = media.probe(str(face_video))
    res = faces.analyse(info, lambda s, f, t: None)
    path = faces.follow_path(res["tracks"], info["duration"])
    p = project.empty()
    p["media"] = [info]
    p["canvas"] = {"w": 360, "h": 640}
    p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": 4, "fit": "suivre", "follow": path}]
    out = tmp_path / "portrait.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr

    def center_x(t):  # milieu des pixels qui ne sont pas le fond bleu-gris
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1",
                              "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], capture_output=True, check=True).stdout
        xs = [(i // 3) % 360 for i in range(0, len(raw), 3)
              if abs(raw[i] - 51) + abs(raw[i + 1] - 68) + abs(raw[i + 2] - 85) > 60]
        return sum(xs) / len(xs)
    for t in (0.6, 2.0, 3.4):
        assert abs(center_x(t) - 180) < 70, (t, center_x(t))
