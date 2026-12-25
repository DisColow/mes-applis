import subprocess
import json
import os
import stat
import sys
import time
import zipfile
from pathlib import Path

import pytest
from conftest import HAS_FFMPEG, needs_ffmpeg

from clap import export, media, project, subtitles

# Sortie de whisper-cli -oj -ml 1 -sow (un mot par segment, temps en millisecondes).
def seg(text, a, b):
    return {"timestamps": {"from": "", "to": ""}, "offsets": {"from": a, "to": b}, "text": text}


SAMPLE = {"result": {"language": "fr"}, "transcription": [
    seg(" Bonjour", 0, 400), seg(" à", 400, 520), seg(" tous", 520, 900), seg(",", 900, 950),
    seg(" et", 1000, 1150), seg(" bienvenue", 1150, 1700), seg(" dans", 1700, 1900),
    seg(" cette", 1900, 2100), seg(" vidéo.", 2100, 2700),
    seg(" [Musique]", 2700, 4000),
    seg(" Aujourd'hui", 4500, 5100), seg(" on", 5100, 5250), seg(" part", 5250, 5500),
    seg(" en", 5500, 5600), seg(" montagne", 5600, 6200), seg(" !", 6200, 6300),
]}


def test_lecture_des_mots():
    words = subtitles.parse_words(SAMPLE)
    texts = [w["text"] for w in words]
    assert texts[:4] == ["Bonjour", "à", "tous,", "et"]
    assert "[Musique]" not in texts
    assert texts[-1] == "montagne !"
    assert words[0] == {"text": "Bonjour", "start": 0.0, "end": 0.4}


def test_style_un_mot_par_sous_titre():
    words = subtitles.parse_words(SAMPLE)
    items = subtitles.build_texts(words, "mot")
    assert len(items) == len(words)
    assert items[0]["text"] == "BONJOUR"
    assert items[2]["text"] == "TOUS"  # la virgule est retirée
    for a, b in zip(items, items[1:]):
        assert a["end"] <= b["start"] + 1e-9  # jamais deux mots à la fois
    assert all(i["auto"] == "subs" for i in items)


def test_style_phrases():
    items = subtitles.build_texts(subtitles.parse_words(SAMPLE), "phrases")
    assert [i["text"] for i in items] == ["Bonjour à tous, et\nbienvenue dans cette vidéo.",
                                          "Aujourd'hui on part en montagne !"]
    assert items[0]["start"] == 0 and items[0]["box"] is True
    assert items[0]["end"] <= items[1]["start"]


def test_style_quelques_mots_et_une_ligne():
    words = subtitles.parse_words(SAMPLE)
    groups = subtitles.build_texts(words, "groupes")
    assert all(len(g["text"].split(" ")) <= 3 for g in groups)
    assert groups[0]["text"] == groups[0]["text"].upper()
    ligne = subtitles.build_texts(words, "ligne", {"upper": False, "color": "#00ff00", "y": 0.1, "box": False})
    assert all("\n" not in i["text"] and len(i["text"]) <= 32 for i in ligne)
    assert ligne[0]["color"] == "#00ff00" and ligne[0]["y"] == 0.1 and ligne[0]["box"] is False


def test_phrase_longue_coupee_et_equilibree():
    words = [{"text": f"mot{i}", "start": i * 0.3, "end": i * 0.3 + 0.25} for i in range(30)]
    items = subtitles.build_texts(words, "phrases")
    for i in items:
        lines = i["text"].split("\n")
        assert len(lines) <= 2 and all(len(line) <= 42 for line in lines)
        assert i["end"] - i["start"] <= subtitles.STYLES["phrases"]["max_dur"] + subtitles.HOLD + 0.01


def test_extraction_de_l_archive_whisper(tmp_path):
    z = tmp_path / "w.zip"
    with zipfile.ZipFile(z, "w") as f:
        f.writestr("Release/whisper-cli" + subtitles.tools.EXE, b"exe")
        f.writestr("Release/whisper.dll", b"dll")
        f.writestr("Release/README.md", b"txt")
    subtitles.extract_bin(z, tmp_path / "bin")
    assert sorted(p.name for p in (tmp_path / "bin").iterdir()) == sorted(["whisper-cli" + subtitles.tools.EXE, "whisper.dll"])


def test_choix_du_binaire_windows():
    rels = [
        {"tag_name": "v9", "prerelease": True, "assets": [{"name": "whisper-bin-x64.zip", "browser_download_url": "pre"}]},
        {"tag_name": "v1.8.1", "assets": [{"name": "whisper-v1.8.1-xcframework.zip", "browser_download_url": "x"}]},
        {"tag_name": "v1.8.0", "assets": [{"name": "whisper-blas-bin-x64.zip", "browser_download_url": "blas"},
                                         {"name": "whisper-bin-x64.zip", "browser_download_url": "bin"}]},
    ]
    assert subtitles.pick_bin_url(rels) == "bin"
    assert subtitles.pick_bin_url([]) is None


FAKE_CLI = r'''#!{python}
import json, os, sys, time
a = sys.argv
if "--help" in a:
    print("  --vad   [false  ] enable Voice Activity Detection (VAD)", file=sys.stderr)
    sys.exit(0)
open(os.path.join(os.path.dirname(a[0]), "appels.txt"), "a").write(" ".join(a[1:]) + "\n")
if "--vad" in a and os.environ.get("FAUX_VAD_EN_PANNE"):
    sys.exit(3)
out = a[a.index("-of") + 1]
assert "-ml" in a and a[a.index("-ml") + 1] == "1" and "-sow" in a and "-oj" in a
open(a[a.index("-f") + 1], "rb").read(44)  # le WAV existe
for p in (25, 50, 75, 100):
    print(f"whisper_print_progress_callback: progress = {p:3d}%", file=sys.stderr, flush=True)
json.dump({sample}, open(out + ".json", "w", encoding="utf-8"))
'''


@needs_ffmpeg
@pytest.mark.skipif(os.name == "nt", reason="faux whisper-cli : script Unix")
@pytest.mark.parametrize("vad_en_panne", [False, True])
def test_transcription_complete_avec_un_faux_whisper(samples, tmp_path, monkeypatch, data_dir, vad_en_panne):
    if vad_en_panne:
        monkeypatch.setenv("FAUX_VAD_EN_PANNE", "1")
    subtitles.vad_path().write_bytes(b"faux detecteur")
    d = tmp_path / "wbin"
    d.mkdir()
    cli = d / "whisper-cli"
    cli.write_text(FAKE_CLI.replace("{python}", sys.executable).replace("{sample}", repr(SAMPLE)))
    cli.chmod(cli.stat().st_mode | stat.S_IEXEC)
    monkeypatch.setenv("CLAP_WHISPER_DIR", str(d))
    subtitles.model_path("tiny").write_bytes(b"faux modele")

    p = project.empty()
    p["media"] = [media.probe(str(samples / "clip.mp4")), media.probe(str(samples / "musique.mp3"))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 3}]
    p["music"] = [{"id": "m", "media": p["media"][1]["id"], "start": 0, "in": 0, "out": 5}]
    events = []
    t = subtitles.Transcriber(lambda e, d: events.append(d))
    t.start(p, "tiny", "fr", with_music=False)
    for _ in range(200):
        if events and events[-1]["state"] in ("done", "error", "cancelled"):
            break
        time.sleep(0.05)
    assert events[-1]["state"] == "done", events[-1]
    assert events[-1]["words"][0]["text"] == "Bonjour"
    assert events[-1]["duration"] == pytest.approx(3)  # sans la musique, qui dure plus longtemps
    assert any(e.get("step") == "whisper" and e["progress"] == 1.0 for e in events)
    appels = (d / "appels.txt").read_text().splitlines()
    assert "--vad" in appels[0] and "ggml-silero" in appels[0]  # Whisper saute les silences
    assert "ggml-tiny-q8_0.bin" in appels[0]  # modèle allégé
    if vad_en_panne:  # détecteur en panne : on recommence en écoutant tout
        assert len(appels) == 2 and "--vad" not in appels[1]
        assert t.info["vad"] is False
    else:
        assert len(appels) == 1 and t.info["vad"] is True


def test_gros_coeurs(tmp_path):
    # 4 petits cœurs à 1,8 GHz, 3 moyens à 2,4 GHz, 1 gros à 3 GHz (téléphone typique)
    for i, f in enumerate([1800000] * 4 + [2400000] * 3 + [3000000]):
        c = tmp_path / f"cpu{i}" / "cpufreq"
        c.mkdir(parents=True)
        (c / "cpuinfo_max_freq").write_text(f"{f}\n")
    assert subtitles.big_cores(str(tmp_path)) == 4
    assert subtitles.big_cores(str(tmp_path / "rien")) == 0


def test_processeur_rapide(tmp_path):
    from clap import android
    recent = "processor : 0\nFeatures : fp asimd evtstrm aes fphp asimdhp asimddp lrcpc\n"
    ancien = "processor : 1\nFeatures : fp asimd evtstrm aes crc32\n"
    (tmp_path / "a").write_text(recent * 8)
    (tmp_path / "b").write_text(recent * 4 + ancien * 4)
    assert android.fast_cpu(str(tmp_path / "a"))
    assert not android.fast_cpu(str(tmp_path / "b"))
    assert not android.fast_cpu(str(tmp_path / "absent"))


@pytest.mark.skipif(not os.environ.get("CLAP_REAL_WHISPER"), reason="vrai Whisper : seulement sur la CI Windows")
def test_vrai_whisper(tmp_path):
    """Voix de synthèse Windows (préparée par le workflow) reconnue par le vrai whisper.cpp."""
    voice = Path(os.environ["CLAP_REAL_WHISPER"])
    info = media.probe(str(voice))
    p = project.empty()
    p["media"] = [info]
    p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": info["duration"]}]
    events = []
    t = subtitles.Transcriber(lambda e, d: events.append(d))
    t.start(p, "tiny", "en", with_music=False)
    for _ in range(3000):
        if events and events[-1]["state"] in ("done", "error", "cancelled"):
            break
        time.sleep(0.1)
    assert events[-1]["state"] == "done", events[-1]
    words = events[-1]["words"]
    joined = " ".join(w["text"].lower() for w in words)
    print(words)
    assert "hello" in joined and "title" in joined  # « subtitles » ou « sub-titles »
    assert t.info.get("vad") is True, t.info  # le détecteur de voix a servi
    assert all(w["end"] > w["start"] for w in words)
    mots = subtitles.build_texts(words, "mot")
    assert len(mots) == len(words) >= 5
    # Export de la vidéo avec un sous-titre par mot.
    p["texts"] = mots
    out = tmp_path / "sous-titres.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    import subprocess
    assert subprocess.run(args, capture_output=True).returncode == 0
    assert out.stat().st_size > 1000


@needs_ffmpeg
def test_export_avec_des_centaines_de_sous_titres(samples, tmp_path):
    """Trop de textes pour une ligne de commande : le graphe passe par un fichier."""
    p = project.empty()
    p["media"] = [media.probe(str(samples / "clip.mp4"))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 3}]
    words = [{"text": f"mot{i}", "start": i * 0.01, "end": i * 0.01 + 0.01} for i in range(300)]
    p["texts"] = subtitles.build_texts(words, "mot")
    out = tmp_path / "beaucoup.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    assert "-filter_complex" not in args
    import subprocess
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr


@needs_ffmpeg
def test_sous_titre_anime_mot_a_mot(samples, tmp_path):
    """Le mot prononcé s'allume en jaune à l'export, à sa place dans la phrase."""
    noir = tmp_path / "noir.png"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "color=c=black:s=1280x720", "-frames:v", "1", str(noir)], check=True)
    p = project.empty()
    p["media"] = [media.probe(str(noir))]
    p["clips"] = [{"id": "1", "media": p["media"][0]["id"], "in": 0, "out": 3}]
    words = [{"text": "UN", "start": 0.0, "end": 0.6}, {"text": "DEUX", "start": 0.6, "end": 1.2},
             {"text": "TROIS", "start": 1.2, "end": 1.8}]
    item = subtitles.build_texts(words, "groupes", {"hl": "#ffd400", "box": False, "y": 0.5})[0]
    assert item["hl"] == "#ffd400" and [w["t"] for w in item["words"]] == ["UN", "DEUX", "TROIS"]
    p["texts"] = [item]
    lay = export.word_layout(item, 1280, 720, export.default_font())
    assert [w["t"] for w in lay["words"]] == ["UN", "DEUX", "TROIS"]
    assert lay["words"][0]["x"] < lay["words"][1]["x"] < lay["words"][2]["x"]
    out = tmp_path / "anime.mp4"
    args, _ = export.build_command(p, str(out), quality="rapide", workdir=str(tmp_path / "w"))
    r = subprocess.run(args, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr

    def yellow_x(t):  # abscisses des pixels jaunes à l'instant t
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", str(out), "-frames:v", "1",
                              "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], capture_output=True, check=True).stdout
        xs = []
        for i in range(0, len(raw), 3):
            rr, gg, bb = raw[i], raw[i + 1], raw[i + 2]
            if rr > 180 and gg > 160 and bb < 90:
                xs.append((i // 3) % 1280)
        return xs
    x1, x2 = yellow_x(0.9), yellow_x(1.5)
    assert x1 and x2
    deux, trois = lay["words"][1]["x"], lay["words"][2]["x"]
    assert deux - 5 <= min(x1) and max(x1) < trois  # « DEUX » allumé, pas « TROIS »
    assert min(x2) >= trois - 5                      # puis « TROIS »


def test_style_tiktok():
    """Style TikTok : 2 mots au plus, en majuscules, au centre, le mot prononcé allumé."""
    words = [{"text": t, "start": i * 0.4, "end": i * 0.4 + 0.35}
             for i, t in enumerate("bonjour à tous et bienvenue dans cette vidéo".split())]
    st = subtitles.STYLES["tiktok"]
    items = subtitles.build_texts(words, "tiktok", {"hl": st["hl"]})
    assert all(len(i["words"]) <= 2 for i in items)
    assert items[0]["text"] == "BONJOUR À" and items[0]["hl"] == "#ffe14d"
    assert items[0]["y"] == st["y"] and not items[0]["box"]
    assert any(s["id"] == "tiktok" and s["hl"] for s in subtitles.status()["styles"])


def test_notification_des_travaux_android(monkeypatch):
    """Android : la progression des travaux va dans une notification, sans en abuser."""
    from clap import android
    appels = []

    class FauxHost:
        @staticmethod
        def workProgress(kind, title, text, frac):
            appels.append(("progress", kind, title, text, frac))

        @staticmethod
        def workDone(kind, title, text, ok):
            appels.append(("done", kind, title, text, ok))

    monkeypatch.setattr(android, "_host", FauxHost)
    w = android.WorkNotifier()
    for i in range(50):  # 50 mises à jour d'un coup : une seule notification
        w.update("subs", {"state": "progress", "progress": i / 100, "text": "Reconnaissance…"})
    w.update("media", {"state": "progress"})  # pas un travail long : ignoré
    w.update("subs", {"state": "done", "words": [{"text": "a"}] * 12})
    w.update("export", {"state": "error", "message": "disque plein"})
    w.update("fun", {"state": "cancelled"})
    assert appels[0] == ("progress", "subs", "Sous-titres automatiques", "Reconnaissance…", 0.0)
    assert len([a for a in appels if a[0] == "progress"]) == 1
    assert appels[1] == ("done", "subs", "Sous-titres automatiques",
                         "12 mots reconnus : ouvre Clap pour ajouter les sous-titres", True)
    assert appels[2][3] == "Échec : disque plein" and appels[2][4] is False
    assert appels[3] == ("done", "fun", "Mode fun", "", False)
