import pytest

from clap import project

MEDIA = [
    {"id": "v", "path": "v.mp4", "kind": "video", "duration": 10, "has_audio": True, "has_video": True},
    {"id": "i", "path": "i.png", "kind": "image", "duration": 0, "has_audio": False, "has_video": True},
    {"id": "a", "path": "a.mp3", "kind": "audio", "duration": 30, "has_audio": True, "has_video": False},
]


def test_longueurs():
    p = project.empty()
    p["media"] = MEDIA
    p["clips"] = [{"id": "1", "media": "v", "in": 2, "out": 8, "speed": 2},
                  {"id": "2", "media": "i", "in": 0, "out": 5},
                  {"id": "3", "media": "v", "in": 0, "out": None}]
    p["music"] = [{"id": "m", "media": "a", "start": 20, "in": 10, "out": 25}]
    assert project.main_length(p) == pytest.approx(3 + 5 + 10)
    assert project.music_end(p) == pytest.approx(35)


def test_normalize_retire_les_elements_orphelins():
    p = project.normalize({"media": MEDIA, "clips": [{"id": "1", "media": "v"}, {"id": "2", "media": "?"}],
                           "music": [{"id": "x", "media": "zz"}], "texts": [{"id": "t"}, "pas un dict"],
                           "zoom": 3})
    assert [c["id"] for c in p["clips"]] == ["1"]
    assert p["music"] == []
    assert len(p["texts"]) == 1
    assert p["zoom"] == 3


def test_normalize_refuse_autre_chose():
    with pytest.raises(ValueError):
        project.normalize(["non"])


def test_sauvegarde_et_lecture(tmp_path):
    p = project.empty()
    p["media"] = MEDIA
    p["texts"] = [{"id": "t", "text": "Été à Noël ✨", "start": 0, "end": 2}]
    f = tmp_path / "essai.clap"
    project.save(p, f)
    assert project.load(f)["texts"][0]["text"] == "Été à Noël ✨"
    (tmp_path / "abime.clap").write_text("{pas du json")
    with pytest.raises(ValueError):
        project.load(tmp_path / "abime.clap")
