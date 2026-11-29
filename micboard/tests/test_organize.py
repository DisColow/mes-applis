from micboard import api as apimod

from test_search_api import FakeEngine, make_api, touch_wav


def test_folders(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    assert a.create_folder("Mes sons", "Rires") == {"rel": "Mes sons/Rires"}
    assert (root / "Mes sons" / "Rires").is_dir()
    assert "existe déjà" in a.create_folder("Mes sons", "Rires")["error"]
    assert "interdits" in a.create_folder("Mes sons", "a/b")["error"]
    assert "réservé" in a.create_folder("Mes sons", "CON")["error"]
    assert "error" in a.create_folder("../..", "x")  # pas de sortie de la bibliothèque
    assert a.create_folder("", "Nouvelle catégorie")["rel"] == "Nouvelle catégorie"
    assert any(n["name"] == "Nouvelle catégorie" for n in a.tree())

    assert a.rename_folder("Mes sons/Rires", "Fous rires") == {"rel": "Mes sons/Fous rires"}
    touch_wav(root / "Mes sons" / "Fous rires" / "haha.wav")
    a.rescan()
    assert "contient encore" in a.delete_folder("Mes sons/Fous rires")["error"]
    assert a.delete_folder("Nouvelle catégorie")["ok"]
    assert not (root / "Nouvelle catégorie").exists()
    assert "error" in a.delete_folder("")


def test_move_keeps_reply_hotkey_favorite_and_collections(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    src = str(root / "Mes sons" / "klaxon.wav")
    a.set_reply(src, "Pouet pouet")
    a.set_hotkey(src, "f7", "F7")
    a.toggle_favorite(src)
    a.create_collection("Pour Discord", [src])
    a.create_folder("Mes sons", "Bruits")

    r = a.move_sounds([src], "Mes sons/Bruits")
    assert r == {"moved": 1, "errors": []}
    new = str(root / "Mes sons" / "Bruits" / "klaxon.wav")
    assert not (root / "Mes sons" / "klaxon.wav").exists() and (root / "Mes sons" / "Bruits" / "klaxon.wav").exists()
    hit = a.search("pouet")["results"][0]
    assert hit["path"] == new and hit["reply"] == "Pouet pouet" and hit["favorite"] and hit["hotkey"] == "F7"
    assert a.collections() == [{"name": "Pour Discord", "count": 1}]
    assert a.search("", collection="Pour Discord")["results"][0]["path"] == new

    # même nom déjà présent : pas d'écrasement
    touch_wav(root / "Mes sons" / "klaxon.wav")
    a.rescan()
    a.move_sounds([str(root / "Mes sons" / "klaxon.wav")], "Mes sons/Bruits")
    assert (root / "Mes sons" / "Bruits" / "klaxon (2).wav").exists()

    # renommer le dossier : tout suit encore, et c'est gardé au prochain lancement
    a.rename_folder("Mes sons/Bruits", "Klaxons")
    b = apimod.Api(engine=FakeEngine(), cfg_file=tmp_path / "cfg.json")
    hit = b.search("pouet")["results"][0]
    assert hit["dir"] == "Mes sons/Klaxons" and hit["favorite"] and hit["hotkey"] == "F7"
    assert b.collections() == [{"name": "Pour Discord", "count": 1}]


def test_collections(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    go = str(root / "Counter-Strike Source" / "radio" / "go.wav")
    klaxon = str(root / "Mes sons" / "klaxon.wav")
    assert a.create_collection("Top") == {"name": "Top"}
    assert "existe déjà" in a.create_collection("Top")["error"]
    assert a.add_to_collection("Top", [klaxon, go, klaxon]) == {"added": 2}
    assert [x["path"] for x in a.search("", collection="Top")["results"]] == [klaxon, go]  # ordre d'ajout
    assert a.search("go", collection="Top")["total"] == 1
    assert a.collections_of(go) == ["Top"]
    a.remove_from_collection("Top", [klaxon])
    assert [x["path"] for x in a.search("", collection="Top")["results"]] == [go]
    assert a.rename_collection("Top", "Meilleurs") == {"name": "Meilleurs"}
    assert a.collections() == [{"name": "Meilleurs", "count": 1}]
    a.delete_collection("Meilleurs")
    assert a.collections() == [] and (root / "Counter-Strike Source" / "radio" / "go.wav").exists()
