import sys

import pytest

from micboard import system

from test_search_api import make_api, touch_wav


@pytest.fixture(autouse=True)
def no_send2trash(monkeypatch):
    """Hors Windows, on vérifie le repli « dossier Corbeille de MicBoard »."""
    monkeypatch.setitem(sys.modules, "send2trash", None)


def test_delete_goes_to_trash_and_forgets_everything(tmp_path, monkeypatch):
    if sys.platform == "win32":
        pytest.skip("sous Windows, c'est la vraie corbeille (test à part)")
    a, root = make_api(tmp_path, monkeypatch)
    son = str(root / "Mes sons" / "klaxon.wav")
    a.set_reply(son, "Pouet")
    a.set_hotkey(son, "f7", "F7")
    a.toggle_favorite(son)
    a.create_collection("Top", [son])

    r = a.delete_sounds([son])
    assert r == {"deleted": 1, "errors": []}
    assert not (root / "Mes sons" / "klaxon.wav").exists()
    assert (tmp_path / "Corbeille" / "klaxon.wav").exists()  # récupérable, pas effacé
    assert a.search("klaxon")["total"] == 0 and a.search("pouet")["total"] == 0
    assert son not in a._hotkeys and a.favorites() == [] and a.collections() == [{"name": "Top", "count": 0}]
    assert a._replies == {}


def test_delete_refuses_outside_library(tmp_path, monkeypatch):
    a, _root = make_api(tmp_path, monkeypatch)
    dehors = touch_wav(tmp_path / "ailleurs" / "perso.wav")
    r = a.delete_sounds([str(dehors)])
    assert r["deleted"] == 0 and "bibliothèque" in r["errors"][0] and dehors.exists()
    assert "n'existe plus" in a.delete_sounds([str(tmp_path / "sons" / "Mes sons" / "absent.wav")])["errors"][0]


def test_sound_details(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    son = str(root / "Mes sons" / "klaxon.wav")
    a.create_collection("Top", [son])
    d = a.sound_details(son)
    assert d["collections"] == ["Top"] and d["all_collections"] == ["Top"] and d["ext"] == "WAV" and d["size"] > 0
    assert d["dir"] == "Mes sons" and "error" in a.sound_details(str(root / "absent.wav"))


@pytest.mark.skipif(sys.platform != "win32", reason="Windows seulement")
def test_windows_recycle_bin(tmp_path):
    f = touch_wav(tmp_path / "a jeter.wav")
    system.to_trash(f)
    assert not f.exists()
