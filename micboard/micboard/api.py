"""Fonctions appelées par l'interface (window.pywebview.api.* côté JavaScript).

Tout l'état est dans des attributs privés (préfixe _) : pywebview n'expose que les méthodes
publiques, et chaque méthode renvoie des données simples (dict, list, str…) sérialisables en JSON.
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
import threading
import uuid
from pathlib import Path

from . import importers, library
from .audio import AudioEngine, Mixer
from .search import DiskSearch, Index, drives, file_key
from . import convert
from . import hotkeys as hk
from . import system
from .winframe import Frame

APP = "MicBoard"
CATEGORY_STYLE = {  # couleur et icône de chaque catégorie dans l'interface
    "Wolfenstein Enemy Territory": {"color": "#9bb35a", "icon": "helmet", "short": "W:ET"},
    "Warcraft III - Paysans": {"color": "#e0b84a", "icon": "hammer", "short": "WC3"},
    "Counter-Strike Source": {"color": "#f08a3c", "icon": "target", "short": "CS:S"},
    "Mes sons": {"color": "#7aa2ff", "icon": "music", "short": "Perso"},
}
FALLBACK_COLORS = ["#c38bff", "#4fd1c5", "#ff7a9a", "#a3e635"]


def config_path() -> Path:
    base = Path(os.environ.get("APPDATA", Path.home() / ".config"))
    return base / APP / "config.json"


class Api:
    def __init__(self, engine: AudioEngine | None = None, cfg_file: Path | None = None):
        self._cfg_file = cfg_file or config_path()
        self._cfg = self._load()
        self._root = Path(self._cfg.get("sounds_root") or library.default_root())
        library.ensure_root(self._root)
        self._mixer = Mixer()
        self._engine = engine or AudioEngine(self._mixer)
        self._engine.mixer = self._mixer
        self._cache = library.SoundCache()
        self._hotkeys: dict[str, str] = self._cfg.get("hotkeys", {})
        if self._cfg.get("hotkeys_version") != 2:  # anciens raccourcis enregistrés en QWERTY
            self._hotkeys = {p: hk.migrate(c) for p, c in self._hotkeys.items()}
            if self._cfg.get("stop_hotkey"):
                self._cfg["stop_hotkey"] = hk.migrate(self._cfg["stop_hotkey"])
            self._cfg["hotkeys_version"] = 2
        self._hotkey_labels: dict[str, str] = self._cfg.get("hotkey_labels", {})  # combinaison -> nom capturé
        self._favorites: list[str] = self._cfg.get("favorites", [])
        self._durations: dict[str, float] = {}
        self._tags: dict[str, dict] = {}  # chemin -> {"title", "comment", "duration"}
        self._tag_cache = library.TagCache(self._cfg_file.parent / "tags.json", self._tag_encoding())
        # Répliques saisies par l'utilisateur : chemin relatif à la bibliothèque -> texte. Gardées à
        # part, sans modifier les fichiers audio ; elles passent avant le titre des métadonnées.
        self._replies_file = self._cfg_file.parent / "repliques.json"
        self._replies: dict[str, str] = self._load_replies()
        self._lib_version = 0             # change quand des noms arrivent des métadonnées
        self._scan_id = 0
        self._disk: dict[str, DiskSearch] = {}
        self._media_jobs: dict[str, "MediaJob"] = {}
        self._window = None
        self._frame = Frame()
        self._tray = None            # icône de la zone de notification (créée par app.py)
        self._tray_hint_shown = False
        self._last_running = False
        self._message = ""
        self._apply_mix()
        self.rescan()
        self._register_hotkeys()

    def _attach(self, window) -> None:
        self._window = window
        self._frame.attach(window)

    # --- barre de titre maison (fenêtre sans cadre Windows) ---------------------------------------
    def win_minimize(self) -> None:
        """Réduire : dans la zone de notification si c'est activé (et possible), sinon dans la barre
        des tâches."""
        if self._cfg.get("tray_minimize", True) and self._tray is not None and self._tray.available:
            self._window.hide()
            if not self._tray_hint_shown:
                self._tray_hint_shown = True
                self._tray.notify("MicBoard continue ici : tes raccourcis marchent toujours. "
                                  "Clique sur l'icône pour le rouvrir.")
        else:
            self._frame.minimize()

    def _show_window(self) -> None:
        """Rouvre la fenêtre depuis la zone de notification."""
        if self._window is not None:
            self._window.show()
            self._window.restore()

    def _tray_toggle_live(self) -> None:
        if self._engine.running:
            self.stop_engine()
        else:
            r = self.start()
            if not r["ok"] and self._tray is not None:
                self._tray.notify(r["error"])
        if self._tray is not None:
            self._tray.refresh()

    def _on_window_ready(self) -> None:
        """Après l'ouverture : activer le micro automatiquement si c'est demandé."""
        if self._cfg.get("start_live") and not self._engine.running:
            r = self.start()
            if not r["ok"]:
                self._message = r["error"]
        if self._tray is not None:
            self._tray.refresh()

    def win_toggle_max(self) -> bool:
        return self._frame.toggle_maximize()

    def win_close(self) -> None:
        self._frame.close()

    def win_geometry(self) -> dict:
        return self._frame.geometry()

    def win_set_geometry(self, x: float, y: float, w: float, h: float) -> None:
        self._frame.set_geometry(x, y, w, h)

    # --- configuration -----------------------------------------------------------------
    def _load(self) -> dict:
        try:
            return json.loads(self._cfg_file.read_text(encoding="utf-8"))
        except Exception:
            return {}

    def _save(self) -> None:
        used = set(self._hotkeys.values()) | {self._cfg.get("stop_hotkey", "")}
        self._hotkey_labels = {c: l for c, l in self._hotkey_labels.items() if c in used}
        self._cfg.update(hotkeys=self._hotkeys, favorites=self._favorites, sounds_root=str(self._root),
                         hotkey_labels=self._hotkey_labels)
        try:
            self._cfg_file.parent.mkdir(parents=True, exist_ok=True)
            self._cfg_file.write_text(json.dumps(self._cfg, indent=2, ensure_ascii=False), encoding="utf-8")
        except OSError:
            pass

    def _mix_cfg(self) -> dict:
        return {"sound_volume": self._cfg.get("sound_volume", 0.8),
                "mic_volume": self._cfg.get("mic_volume", 1.0),
                "monitor_volume": self._cfg.get("monitor_volume", 0.6),
                "mic_enabled": self._cfg.get("mic_enabled", True),
                "exclusive": self._cfg.get("exclusive", False)}

    def _apply_mix(self) -> None:
        c = self._mix_cfg()
        m = self._mixer
        m.sound_gain, m.mic_gain, m.monitor_gain = c["sound_volume"], c["mic_volume"], c["monitor_volume"]
        m.mic_enabled, m.exclusive = c["mic_enabled"], c["exclusive"]

    # --- bibliothèque --------------------------------------------------------------------
    def rescan(self) -> dict:
        tree = library.scan(self._root)
        files: list[Path] = []

        def collect(node):
            files.extend(node["files"])
            for sub in node["dirs"].values():
                collect(sub)
        collect(tree)
        self._tree = tree
        self._index = Index(self._root, files)
        self._favorites = [f for f in self._favorites if Path(f).exists()]
        # Métadonnées déjà connues : appliquées tout de suite ; les autres sont lues en arrière-plan.
        missing = []
        for f in files:
            key = str(f)
            tags = self._tags.get(key) or self._tag_cache.get(key)
            if tags is None:
                missing.append(f)
                if self._reply_of(key):  # la réplique s'affiche sans attendre la lecture des balises
                    self._index.set_name(key, *self._display(key, None))
            else:
                self._apply_tags(key, tags)
        self._scan_id += 1
        self._lib_version += 1
        threading.Thread(target=self._read_tags, args=(missing, self._scan_id, {str(f) for f in files}),
                         daemon=True).start()
        return self.categories()

    def _tag_encoding(self) -> str:
        enc = self._cfg.get("tag_encoding", "auto")
        return enc if enc in library.TAG_ENCODINGS else "auto"

    def set_tag_encoding(self, encoding: str) -> dict:
        """Change l'encodage des balises non UTF-8 : le cache est vidé et tout est relu."""
        if encoding not in library.TAG_ENCODINGS:
            return {"error": "Encodage inconnu"}
        self._cfg["tag_encoding"] = encoding
        self._save()
        self._tags.clear()
        self._tag_cache = library.TagCache(self._cfg_file.parent / "tags.json", encoding)
        self.rescan()
        return {"ok": True}

    def _apply_tags(self, key: str, tags: dict) -> bool:
        self._tags[key] = tags
        self._durations[key] = tags.get("duration") or 0.0
        return self._index.set_name(key, *self._display(key, tags))

    # --- répliques ------------------------------------------------------------------------
    def _load_replies(self) -> dict:
        try:
            data = json.loads(self._replies_file.read_text(encoding="utf-8"))
            return {str(k): str(v) for k, v in data.items() if str(v).strip()}
        except Exception:
            return {}

    def _save_replies(self) -> None:
        try:
            self._replies_file.parent.mkdir(parents=True, exist_ok=True)
            self._replies_file.write_text(json.dumps(self._replies, indent=1, ensure_ascii=False, sort_keys=True),
                                          encoding="utf-8")
        except OSError:
            pass

    def _rel(self, key: str) -> str:
        try:
            return Path(key).relative_to(self._root).as_posix()
        except ValueError:
            return Path(key).as_posix()

    def _reply_of(self, key: str) -> str:
        return self._replies.get(self._rel(key), "")

    def _display(self, key: str, tags: dict | None) -> tuple[str, str]:
        """Nom affiché : la réplique saisie, sinon le titre, le commentaire, le nom du fichier."""
        reply = self._reply_of(key)
        if reply:
            return reply, "reply"
        return library.display_name(Path(key).stem, tags)

    def set_reply(self, path: str, text: str) -> dict:
        """Enregistre (ou efface, si `text` est vide) la réplique d'un son ; renvoie le son à jour."""
        e = self._index._by_path.get(str(path))
        if e is None:
            return {"error": "Son introuvable dans la bibliothèque"}
        text = " ".join(str(text or "").split())[:300]
        rel = self._rel(str(path))
        if text:
            self._replies[rel] = text
        else:
            self._replies.pop(rel, None)
        self._save_replies()
        self._index.set_name(str(path), *self._display(str(path), self._tags.get(str(path))))
        self._lib_version += 1
        return self._entry_dict(e)

    def replies_queue(self, folder: str = "", only_missing: bool = True, limit: int = 3000) -> dict:
        """Sons d'un dossier (et de ses sous-dossiers), dans l'ordre des fichiers, pour les transcrire
        à la suite. `only_missing` : seulement ceux qui n'ont pas encore de réplique."""
        from .search import file_key
        pool = [e for e in self._index.entries if Index.in_folder(e, folder or "")]
        total = len(pool)
        if only_missing:
            pool = [e for e in pool if not self._reply_of(str(e.path))]
        pool.sort(key=lambda e: (e.rel_dir.lower(), file_key(e.path)))
        return {"items": [self._entry_dict(e) for e in pool[:int(limit)]], "count": len(pool), "total": total}

    def _read_tags(self, files: list[Path], scan_id: int, all_keys: set[str]) -> None:
        """Lit titre, commentaire et durée des fichiers pas encore en cache (tâche de fond)."""
        changed = 0
        for i, f in enumerate(files):
            if scan_id != self._scan_id:  # une nouvelle analyse a été lancée entre-temps
                return
            key = str(f)
            tags = library.read_tags(key, self._tag_cache.encoding)
            self._tag_cache.put(key, tags)
            changed += self._apply_tags(key, tags)
            if changed and i % 100 == 99:  # l'interface se met à jour par paquets
                self._lib_version += 1
                changed = 0
        if changed:
            self._lib_version += 1
        self._tag_cache.save(keep=all_keys)

    def _measure(self, files: list[Path]) -> None:  # utilisé par les outils de test
        for f in files:
            self._apply_tags(str(f), library.read_tags(f, self._tag_encoding()))

    def categories(self) -> list[dict]:
        counts = self._index.categories()
        names = [d.name for d in sorted(self._root.iterdir(), key=lambda p: p.name.lower()) if d.is_dir()]
        ordered = [c for c in library.DEFAULT_CATEGORIES if c in names] + \
                  [c for c in names if c not in library.DEFAULT_CATEGORIES]
        out = []
        for i, name in enumerate(ordered):
            style = CATEGORY_STYLE.get(name, {"color": FALLBACK_COLORS[i % len(FALLBACK_COLORS)],
                                              "icon": "folder", "short": name[:5]})
            out.append({"name": name, "count": counts.get(name, 0), **style})
        return out

    def _entry_dict(self, e) -> dict:
        key = str(e.path)
        tags = self._tags.get(key) or {}
        return {"path": key, "name": e.name, "source": e.source, "file": e.path.name,
                "reply": self._reply_of(key),
                "title": tags.get("title", ""), "comment": tags.get("comment", ""),
                "category": e.category, "folder": e.folder, "dir": e.rel_dir,
                "duration": self._durations.get(key),
                "favorite": key in self._favorites, "hotkey": self._hk_label(self._hotkeys.get(key, ""))}

    # --- arborescence ------------------------------------------------------------------
    def _node(self, rel: str) -> dict | None:
        node = self._tree
        for part in [p for p in rel.split("/") if p]:
            node = node["dirs"].get(part)
            if node is None:
                return None
        return node

    @staticmethod
    def _count(node: dict) -> int:
        return len(node["files"]) + sum(Api._count(n) for n in node["dirs"].values())

    def _dest(self, rel: str) -> Path:
        """Chemin absolu d'un dossier de la bibliothèque, sans pouvoir en sortir."""
        target = (self._root / rel).resolve()
        if not target.is_relative_to(self._root.resolve()):
            raise ValueError("Dossier hors de la bibliothèque")
        return target

    def _ordered_dirs(self, node: dict, rel: str) -> list[str]:
        names = list(node["dirs"])
        if not rel:  # les catégories des jeux d'abord
            return [c for c in library.DEFAULT_CATEGORIES if c in names] + \
                   [c for c in names if c not in library.DEFAULT_CATEGORIES]
        return names

    def tree(self) -> list[dict]:
        """Arborescence complète des dossiers, pour la barre latérale."""
        def build(node, rel):
            out = []
            for name in self._ordered_dirs(node, rel):
                sub = node["dirs"][name]
                r = f"{rel}/{name}" if rel else name
                out.append({"name": name, "rel": r, "count": self._count(sub), "children": build(sub, r)})
            return out
        return build(self._tree, "")

    def browse(self, rel: str = "", limit: int = 400) -> dict:
        """Contenu d'un dossier : fil d'Ariane, sous-dossiers et sons qu'il contient directement."""
        node = self._node(rel)
        if node is None:
            rel, node = "", self._tree
        parts = [p for p in rel.split("/") if p]
        crumbs = [{"name": p, "rel": "/".join(parts[:i + 1])} for i, p in enumerate(parts)]
        folders = []
        for name in self._ordered_dirs(node, rel):
            sub = node["dirs"][name]
            folders.append({"name": name, "rel": f"{rel}/{name}" if rel else name,
                            "count": self._count(sub), "subfolders": len(sub["dirs"])})
        here = sorted((e for e in self._index.entries if e.rel_dir == rel), key=lambda e: file_key(e.path))
        return {"rel": rel, "crumbs": crumbs, "folders": folders, "total": len(here),
                "count": self._count(node), "files": [self._entry_dict(e) for e in here[:int(limit)]],
                "path": str(self._root / rel) if rel else str(self._root)}

    def search(self, query: str = "", folder: str = "", favorites: bool = False,
               limit: int = 240) -> dict:
        only = set(self._favorites) if favorites else None
        results, total = self._index.search(query, folder or None, int(limit), only)
        if favorites and not query:
            order = {p: i for i, p in enumerate(self._favorites)}
            results.sort(key=lambda e: order.get(str(e.path), 0))
        return {"results": [self._entry_dict(e) for e in results], "total": total,
                "library_total": len(self._index.entries)}

    def favorites(self) -> list[dict]:
        by_path = {str(e.path): e for e in self._index.entries}
        return [self._entry_dict(by_path[p]) for p in self._favorites if p in by_path]

    def toggle_favorite(self, path: str) -> bool:
        if path in self._favorites:
            self._favorites.remove(path)
        else:
            self._favorites.append(path)
        self._save()
        return path in self._favorites

    def random_sound(self, folder: str = "") -> dict | None:
        import random
        pool = [e for e in self._index.entries if Index.in_folder(e, folder)]
        if not pool:
            return None
        e = random.choice(pool)
        self.play(str(e.path))
        return self._entry_dict(e)

    # --- lecture ------------------------------------------------------------------------
    def play(self, path: str) -> dict:
        try:
            data = self._cache.get(path)
        except Exception as e:
            return {"ok": False, "error": f"Lecture impossible : {e}"}
        if not self._engine.running:
            return {"ok": False, "error": "Active d’abord le micro : bouton « Micro hors ligne » en haut à gauche."}
        self._mixer.play(data, tag=path)
        return {"ok": True}

    def preview(self, path: str) -> dict:
        """Écoute dans le casque seulement (n'est pas envoyé dans le micro)."""
        try:
            data = self._cache.get(path)
            sinks = self._engine.preview_sinks(self._device("monitor", "output"))
        except Exception as e:
            return {"ok": False, "error": f"Pré-écoute impossible : {e}"}
        if not self._mixer.play(data, tag=path, sinks=sinks):
            return {"ok": False, "error": "Choisis un « Retour casque » dans les réglages pour la pré-écoute."}
        return {"ok": True}

    def stop(self, path: str = "") -> None:
        if path:
            self._mixer.stop(path)
        else:
            self._mixer.stop_all()

    def status(self) -> dict:
        if self._engine.running != self._last_running:  # coche du menu de l'icône à jour
            self._last_running = self._engine.running
            if self._tray is not None:
                self._tray.refresh()
        mic, out = self._mixer.levels()
        msg, self._message = self._message, ""
        return {"running": self._engine.running, "playing": self._mixer.active(), "lib_version": self._lib_version,
                "mic_level": mic, "out_level": out, "message": msg}

    # --- mélange ------------------------------------------------------------------------
    def set_mix(self, key: str, value) -> None:
        if key in self._mix_cfg():
            self._cfg[key] = value
            self._apply_mix()
            self._save()

    # --- périphériques -------------------------------------------------------------------
    def devices(self) -> dict:
        try:
            apis = AudioEngine.host_apis()
        except Exception as e:
            return {"error": f"Audio indisponible : {e}", "apis": []}
        api = self._cfg.get("host_api")
        if api not in apis:
            api = next((a for a in ("Windows DirectSound", "MME") if a in apis), apis[0] if apis else "")
        inputs = [n for _i, n in AudioEngine.devices(api, "input")]
        outputs = [n for _i, n in AudioEngine.devices(api, "output")]

        def pick(saved, names, prefer=None, avoid="cable", allow_none=True):
            if saved in names or (allow_none and saved == ""):
                return saved
            for n in names:
                if prefer and prefer in n.lower():
                    return n
            others = [n for n in names if avoid not in n.lower()]
            return others[0] if others else ("" if allow_none else (names[0] if names else ""))

        sel = {"host_api": api,
               "mic": pick(self._cfg.get("mic"), inputs),
               "cable": pick(self._cfg.get("cable"), outputs, prefer="cable input", avoid="\0", allow_none=False),
               "monitor": pick(self._cfg.get("monitor"), outputs)}
        return {"apis": apis, "inputs": inputs, "outputs": outputs, "selected": sel,
                "cable_found": any("cable" in n.lower() for n in outputs), **self._mix_cfg(),
                "stop_hotkey": self._hk_label(self._cfg.get("stop_hotkey", "")), "sounds_root": str(self._root),
                "tag_encoding": self._tag_encoding(),
                "convert_format": self._convert_format(),
                "convert_formats": [{"id": k, "label": v} for k, v in convert.FORMAT_LABELS.items()],
                "tray_minimize": bool(self._cfg.get("tray_minimize", True)),
                "tray_available": bool(self._tray is not None and self._tray.available),
                "start_live": bool(self._cfg.get("start_live", False)),
                "autostart": bool(system.autostart_get()), "autostart_supported": system.autostart_supported(),
                "tag_encodings": [{"id": k, "label": v} for k, v in library.TAG_ENCODINGS.items()]}

    def set_device(self, key: str, value: str) -> dict:
        if key in ("host_api", "mic", "cable", "monitor"):
            self._cfg[key] = value
            if key == "host_api":
                for k in ("mic", "cable", "monitor"):
                    self._cfg.pop(k, None)
            self._engine.close_preview()
            self._save()
        return self.devices()

    def _device(self, key: str, kind: str) -> int | None:
        name = self._cfg.get(key)
        if not name:
            return None
        api = self._cfg.get("host_api") or self.devices()["selected"]["host_api"]
        return next((i for i, n in AudioEngine.devices(api, kind) if n == name), None)

    def start(self) -> dict:
        sel = self.devices().get("selected")
        if not sel:
            return {"ok": False, "error": "Aucun périphérique audio."}
        self._cfg.update(sel)
        cable = self._device("cable", "output")
        if cable is None:
            return {"ok": False, "error": "Choisis la sortie « CABLE Input » dans les réglages."}
        try:
            self._engine.start(self._device("mic", "input"), cable, self._device("monitor", "output"))
        except Exception as e:
            return {"ok": False, "error": f"Impossible d'ouvrir les périphériques : {e}. "
                                          "Essaie le pilote « MME » dans les réglages."}
        self._save()
        return {"ok": True}

    def stop_engine(self) -> None:
        self._engine.stop()

    # --- raccourcis clavier globaux ------------------------------------------------------------
    def _hk_label(self, combo: str) -> str:
        return hk.label(combo, self._hotkey_labels.get(combo, ""))

    def set_hotkey(self, path: str, combo: str, captured: str = "") -> str:
        """`combo` vient de l'interface (« ctrl+KeyQ ») avec le nom qu'elle a affiché (« Ctrl + A ») ;
        renvoie le nom lisible du raccourci."""
        combo = hk.normalize(combo)
        if combo and captured:
            self._hotkey_labels[combo] = captured
        if self._cfg.get("stop_hotkey") == combo:
            self._cfg["stop_hotkey"] = ""
        for p, c in list(self._hotkeys.items()):
            if c == combo:
                del self._hotkeys[p]
        if combo:
            self._hotkeys[path] = combo
        else:
            self._hotkeys.pop(path, None)
        self._register_hotkeys()
        self._save()
        return self._hk_label(combo)

    def set_stop_hotkey(self, combo: str, captured: str = "") -> str:
        combo = hk.normalize(combo)
        if combo and captured:
            self._hotkey_labels[combo] = captured
        for p, c in list(self._hotkeys.items()):
            if c == combo:
                del self._hotkeys[p]
        self._cfg["stop_hotkey"] = combo
        self._register_hotkeys()
        self._save()
        return self._hk_label(combo)

    def _hotkey_play(self, path: str) -> None:
        r = self.play(path)
        if not r["ok"]:
            self._message = r["error"]
            if self._tray is not None and not self._window_visible():
                self._tray.notify(r["error"])  # fenêtre cachée : bulle près de l'horloge

    def _window_visible(self) -> bool:
        try:
            return not getattr(self._window, "hidden", False) and self._window is not None
        except Exception:
            return False

    def _hotkey_backend(self):
        """Sous Windows : RegisterHotKey (winhotkeys). Ailleurs : le module keyboard."""
        if self.__dict__.get("_backend") is None:
            import sys
            if sys.platform == "win32":
                from .winhotkeys import WinHotkeys
                self._backend = WinHotkeys()
            else:
                self._backend = _KeyboardBackend()
        return self._backend

    def _register_hotkeys(self) -> None:
        try:
            backend = self._hotkey_backend()
            backend.clear()
        except Exception as e:
            self._message = f"Raccourcis clavier indisponibles : {e}"
            return
        failed = []

        def add(combo, callback):
            try:
                backend.add(combo, callback)
            except Exception as e:
                failed.append(f"{self._hk_label(combo)} ({e})")

        for path, combo in self._hotkeys.items():
            if Path(path).exists():
                add(combo, lambda p=path: self._hotkey_play(p))
        if self._cfg.get("stop_hotkey"):
            add(self._cfg["stop_hotkey"], self._mixer.stop_all)
        if failed:  # jamais d'échec silencieux : l'interface l'affiche
            self._message = "Raccourci impossible à activer : " + ", ".join(failed)

    # --- recherche sur le PC -------------------------------------------------------------
    def disk_roots(self) -> list[dict]:
        home = Path.home()
        out = [{"path": str(home), "label": "Mon dossier utilisateur"}]
        for d in drives():
            if d != str(home):
                out.append({"path": d, "label": f"Disque {d.rstrip(os.sep)}"})
        return out

    def pick_folder(self) -> str | None:
        return self._dialog("folder", str(Path.home()))

    def disk_search(self, query: str, roots: list[str]) -> str:
        for s in self._disk.values():
            s.cancel()
        sid = uuid.uuid4().hex
        self._disk = {sid: DiskSearch(roots, query, encoding=self._tag_encoding()).start()}
        return sid

    def disk_poll(self, sid: str, since: int = 0) -> dict:
        s = self._disk.get(sid)
        if not s:
            return {"results": [], "total": 0, "done": True, "dirs": 0, "files": 0, "current": ""}
        return s.poll(int(since))

    def disk_cancel(self) -> None:
        for s in self._disk.values():
            s.cancel()

    def add_files(self, paths: list[str], folder: str = "Mes sons") -> dict:
        n = importers.import_files(paths, self._dest(folder or "Mes sons"))
        self.rescan()
        return {"added": n}

    def import_folder_path(self, src: str, folder: str = "") -> dict:
        """Copie un dossier (et toute son arborescence) dans `folder` de la bibliothèque. Les vidéos
        qu'il contient sont converties en tâche de fond, à leur place dans l'arborescence (« job »)."""
        try:
            n, created = importers.import_folder(Path(src), self._dest(folder))
        except Exception as e:
            return {"error": str(e)}
        src = Path(src)
        items = []
        for root, _dirs, files in os.walk(src):
            for f in sorted(files, key=str.lower):
                if convert.is_convertible(f):
                    rel = (Path(root) / f).relative_to(src)
                    items.append((str(Path(root) / f), created / rel.parent))
        self.rescan()
        out = {"added": n, "rel": created.relative_to(self._root).as_posix()}
        if items:
            out["job"] = self._start_media_job(items, out["rel"])
            out["to_convert"] = len(items)
        return out

    def import_folder(self, folder: str = "") -> dict:
        """Demande un dossier à importer dans `folder` (« » = nouvelle catégorie)."""
        src = self._dialog("folder", str(Path.home()))
        if not src:
            return {"cancelled": True}
        return self.import_folder_path(src, folder)

    def pick_files(self) -> dict:
        """Choix de sons et de vidéos à importer ; l'import lui-même passe par import_media."""
        video = ";".join(f"*{e}" for e in sorted(convert.CONVERTIBLE))
        src = self._dialog("file", "", (f"Sons et vidéos (*.wav;*.ogg;*.flac;*.mp3;{video})",
                                        f"Vidéos ({video})", "Tous les fichiers (*.*)"), multiple=True)
        return {"paths": src} if src else {"cancelled": True}

    # --- import de sons et de vidéos (tâche de fond) ------------------------------------------------
    def _convert_format(self) -> str:
        fmt = self._cfg.get("convert_format", "mp3")
        return fmt if fmt in convert.FORMATS else "mp3"

    def set_convert_format(self, fmt: str) -> dict:
        if fmt in convert.FORMATS:
            self._cfg["convert_format"] = fmt
            self._save()
        return self.devices()

    def import_media(self, paths: list[str], folder: str = "Mes sons") -> dict:
        """Importe des sons (copiés) et des vidéos (converties) dans `folder`. Renvoie l'identifiant
        d'une tâche à suivre avec media_poll."""
        try:
            dest = self._dest(folder or "Mes sons")
        except Exception as e:
            return {"error": str(e)}
        items = [(p, dest) for p in paths]
        return {"job": self._start_media_job(items, Path(dest).relative_to(self._root).as_posix())}

    def _start_media_job(self, items: list, rel: str) -> str:
        job = MediaJob(items, self._convert_format(), rel, on_done=self.rescan)
        self._media_jobs[job.id] = job
        job.start()
        return job.id

    def media_poll(self, job: str) -> dict:
        j = self._media_jobs.get(job)
        return j.state() if j else {"done": True, "added": 0, "errors": [], "n": 0, "i": 0, "progress": 1}

    def media_cancel(self, job: str) -> None:
        j = self._media_jobs.get(job)
        if j:
            j.cancel()

    # --- imports depuis les jeux -----------------------------------------------------------
    def _dialog(self, kind: str, directory: str = "", file_types=(), multiple: bool = False):
        import webview
        dlg = {"folder": webview.FOLDER_DIALOG, "file": webview.OPEN_DIALOG}[kind]
        res = self._window.create_file_dialog(dlg, directory=directory, file_types=tuple(file_types),
                                              allow_multiple=multiple)
        if not res:
            return None
        if isinstance(res, str):
            return [res] if multiple else res
        return list(res) if multiple else res[0]

    def import_game(self, game: str, voices_only: bool = True) -> dict:
        try:
            if game == "et":
                c = importers.et_candidates()
                src = self._dialog("folder", str(c[0]) if c else "")
                if not src:
                    return {"cancelled": True}
                n = importers.import_et(Path(src), self._root / "Wolfenstein Enemy Territory", voices_only)
            elif game == "css":
                c = importers.css_candidates()
                src = self._dialog("file", str(c[0].parent) if c else "",
                                   ("Archive VPK (*_dir.vpk)", "Tous les fichiers (*.*)"))
                if not src:
                    return {"cancelled": True}
                n = importers.import_css(Path(src), self._root / "Counter-Strike Source", voices_only)
            elif game == "wc3":
                src = self._dialog("folder")
                if not src:
                    return {"cancelled": True}
                n = importers.import_wc3(Path(src), self._root / "Warcraft III - Paysans", True)
            elif game == "files":
                src = self._dialog("file", "", ("Sons (*.wav;*.ogg;*.flac;*.mp3)", "Tous les fichiers (*.*)"),
                                   multiple=True)
                if not src:
                    return {"cancelled": True}
                n = importers.import_files(src, self._root / "Mes sons")
            else:
                return {"error": "Jeu inconnu"}
        except Exception as e:
            return {"error": str(e)}
        self.rescan()
        return {"added": n}

    # --- divers ------------------------------------------------------------------------
    def open_folder(self, path: str = "") -> None:
        target = Path(path) if path else self._root
        if target.is_file():
            target = target.parent
        if sys.platform == "win32":
            os.startfile(target)  # type: ignore[attr-defined]
        else:
            subprocess.Popen(["xdg-open", str(target)])

    def change_root(self) -> dict:
        src = self._dialog("folder", str(self._root))
        if src:
            self._root = Path(src)
            library.ensure_root(self._root)
            self._save()
            self.rescan()
        return self.devices()

    # --- assistant de configuration ------------------------------------------------------
    def first_run(self) -> bool:
        """Vrai tant que l'assistant de configuration n'a jamais été terminé."""
        return not self._cfg.get("setup_done")

    def setup_done(self, done: bool = True) -> None:
        self._cfg["setup_done"] = bool(done)
        self._save()

    def setup_status(self, refresh: bool = False) -> dict:
        """État de chaque étape, pour les coches de l'assistant."""
        if refresh and not self._engine.running:
            try:
                self._engine.close_preview()
                AudioEngine.refresh_devices()
            except Exception:
                pass
        dev = self.devices()
        sel = dev.get("selected", {})
        return {"cable_found": dev.get("cable_found", False), "mic": sel.get("mic", ""),
                "cable": sel.get("cable", ""), "monitor": sel.get("monitor", ""),
                "cable_ok": "cable" in sel.get("cable", "").lower(),
                "running": self._engine.running, "sounds": len(self._index.entries),
                "setup_done": bool(self._cfg.get("setup_done")), "error": dev.get("error", "")}

    def play_test(self) -> dict:
        """Petit carillon de test (deux notes), envoyé dans le micro et le casque."""
        if not self._engine.running:
            return {"ok": False, "error": "Active d'abord le micro."}
        import numpy as np
        from .audio import SAMPLE_RATE
        t = np.arange(int(0.22 * SAMPLE_RATE)) / SAMPLE_RATE
        env = np.minimum(1, t * 80) * np.exp(-t * 9)
        notes = [np.sin(2 * np.pi * f * t) * env for f in (660, 880)]
        gap = np.zeros(int(0.03 * SAMPLE_RATE))
        tone = np.concatenate([notes[0], gap, notes[1], gap, notes[1] * 0.6]).astype(np.float32) * 0.6
        self._mixer.play(tone, tag="__test__")
        return {"ok": True}

    def open_url(self, which: str) -> None:
        """Ouvre une page connue dans le navigateur (liste fermée : pas d'adresse venant de la page)."""
        import webbrowser
        urls = {"vbcable": "https://vb-audio.com/Cable/"}
        if which in urls:
            webbrowser.open(urls[which])

    def open_sound_settings(self) -> None:
        """Ouvre le panneau Son de Windows, onglet Enregistrement (micro par défaut)."""
        if sys.platform == "win32":
            subprocess.Popen(["control", "mmsys.cpl,,1"])

    # --- démarrage et zone de notification ----------------------------------------------------------
    def set_option(self, key: str, value: bool) -> dict:
        """Réglages simples (oui/non) : réduire dans la zone de notification, micro actif au lancement."""
        if key in ("tray_minimize", "start_live"):
            self._cfg[key] = bool(value)
            self._save()
        return self.devices()

    def set_autostart(self, enabled: bool) -> dict:
        """Lancer MicBoard avec Windows (caché dans la zone de notification)."""
        if not system.autostart_supported():
            return {"error": "Disponible seulement dans MicBoard.exe, sous Windows."}
        try:
            system.autostart_set(bool(enabled))
        except OSError as e:
            return {"error": f"Impossible de modifier le démarrage de Windows : {e}"}
        return {"ok": True, "autostart": bool(system.autostart_get())}

    def shutdown(self) -> None:
        if self._tray is not None:
            self._tray.stop()
        self.disk_cancel()
        self._engine.stop()
        self._engine.close_preview()


class _KeyboardBackend:
    """Raccourcis par le module keyboard (hors Windows, pour le développement)."""

    def clear(self) -> None:
        import keyboard
        keyboard.unhook_all_hotkeys()

    def add(self, combo: str, callback) -> None:
        import keyboard
        keyboard.add_hotkey(hk.for_keyboard(combo), callback)


class MediaJob:
    """Import de sons et de vidéos en tâche de fond : les sons sont copiés, les vidéos converties.
    `items` : liste de (fichier source, dossier de destination)."""

    def __init__(self, items: list, fmt: str, rel: str, on_done=None):
        self.id = uuid.uuid4().hex
        self.items, self.fmt, self.rel, self.on_done = items, fmt, rel, on_done
        self.i, self.current, self.part = 0, "", 0.0
        self.added, self.converted, self.errors = 0, 0, []
        self.done = False
        self._cancel = threading.Event()

    def start(self) -> None:
        threading.Thread(target=self._run, name="import-medias", daemon=True).start()

    def cancel(self) -> None:
        self._cancel.set()

    def _run(self) -> None:
        try:
            for self.i, (src, dest) in enumerate(self.items):
                if self._cancel.is_set():
                    break
                src, dest = Path(src), Path(dest)
                self.current, self.part = src.name, 0.0
                try:
                    if library.is_audio(src):
                        self.added += importers.import_files([str(src)], dest)
                    elif convert.is_convertible(src):
                        convert.extract_audio(src, convert.output_path(src, dest, self.fmt), self.fmt,
                                              lambda p: setattr(self, "part", p))
                        self.added += 1
                        self.converted += 1
                    else:
                        self.errors.append(f"{src.name} : ce n'est ni un son ni une vidéo")
                except Exception as e:
                    self.errors.append(f"{src.name} : {e}")
            self.i = len(self.items)
        finally:
            if self.on_done:
                try:
                    self.on_done()
                except Exception:
                    pass
            self.done = True

    def state(self) -> dict:
        n = max(1, len(self.items))
        return {"done": self.done, "n": len(self.items), "i": self.i, "current": self.current,
                "progress": min(1.0, (min(self.i, n) + (0 if self.done else self.part)) / n),
                "added": self.added, "converted": self.converted, "errors": self.errors,
                "cancelled": self._cancel.is_set(), "rel": self.rel}
