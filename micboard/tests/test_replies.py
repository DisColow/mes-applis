import json

from micboard import api as apimod

from test_search_api import FakeEngine, make_api, touch_wav
from test_tags import write


def test_reply_wins_and_is_searchable(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    p = write(root / "Mes sons" / "Voix" / "phrase01.wav", title="Titre du fichier")
    a.rescan()
    a._measure([p])
    key = str(p)
    assert a.search("titre")["results"][0]["name"] == "Titre du fichier"

    r = a.set_reply(key, "  Allez   on y va !  ")
    assert r["name"] == "Allez on y va !" and r["source"] == "reply" and r["reply"] == "Allez on y va !"
    assert r["title"] == "Titre du fichier"  # le titre d'origine reste connu
    assert a.search("allez")["results"][0]["path"] == key
    assert a.search("phrase01")["total"] == 1  # le nom du fichier marche toujours

    # gardé à part, sans toucher au fichier, et retrouvé au prochain lancement
    saved = json.loads((tmp_path / "repliques.json").read_text(encoding="utf-8"))
    assert saved == {"Mes sons/Voix/phrase01.wav": "Allez on y va !"}
    b = apimod.Api(engine=FakeEngine(), cfg_file=tmp_path / "cfg.json")
    assert b.search("allez")["results"][0]["reply"] == "Allez on y va !"

    r = a.set_reply(key, "")  # effacer : on revient au titre
    assert r["name"] == "Titre du fichier" and r["source"] == "title" and r["reply"] == ""
    assert json.loads((tmp_path / "repliques.json").read_text(encoding="utf-8")) == {}


def test_replies_queue(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    d = root / "Mes sons" / "Pack"
    for f in ["b10.wav", "b2.wav", "a.wav", "Sous/c.wav"]:
        touch_wav(d / f)
    a.rescan()
    q = a.replies_queue("Mes sons/Pack")
    assert [x["file"] for x in q["items"]] == ["a.wav", "b2.wav", "b10.wav", "c.wav"]
    assert q["count"] == 4 and q["total"] == 4
    a.set_reply(str(d / "b2.wav"), "Deuxième")
    q = a.replies_queue("Mes sons/Pack")
    assert [x["file"] for x in q["items"]] == ["a.wav", "b10.wav", "c.wav"] and q["total"] == 4
    assert len(a.replies_queue("Mes sons/Pack", only_missing=False)["items"]) == 4
    assert "error" in a.set_reply(str(tmp_path / "inconnu.wav"), "x")


def test_reply_shown_before_tags_are_read(tmp_path, monkeypatch):
    a, root = make_api(tmp_path, monkeypatch)
    p = touch_wav(root / "Mes sons" / "z.wav")
    a.rescan()
    a.set_reply(str(p), "Ma réplique")
    monkeypatch.setattr(apimod.threading, "Thread", lambda *a_, **k: type("T", (), {"start": lambda s: None})())
    a._tags.clear()
    a.rescan()  # balises pas encore lues (tâche de fond neutralisée) : la réplique s'affiche quand même
    assert a.search("", "Mes sons")["results"][-1]["name"] == "Ma réplique"
