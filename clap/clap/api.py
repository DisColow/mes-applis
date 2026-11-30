"""Fonctions appelées par l'interface (window.pywebview.api.*) et événements renvoyés vers elle."""

from __future__ import annotations

import json
import os
import subprocess
import sys
import threading
from pathlib import Path

from . import APP, __version__, detour, faces, ffmpeg_setup, fun, media, project, subtitles, tools
from .export import AUDIO_FORMATS, VIDEO_FORMATS, ExportError, Exporter

MEDIA_TYPES = ("Médias (" + ";".join("*" + e for e in sorted(media.SUPPORTED_EXT)) + ")",
               "Tous les fichiers (*.*)")
PROJECT_TYPES = ("Projet Clap (*.clap)",)


def _dialog(name: str):
    try:
        import webview
    except ImportError:  # mode navigateur (tools/dev_server.py)
        return name
    fd = getattr(webview, "FileDialog", None)
    if fd is not None:
        return getattr(fd, name)
    return getattr(webview, name + "_DIALOG")


class Api:
    def __init__(self):
        self._window = None
        self._server = None
        self.library = media.Library(notify=self._emit)
        self.exporter = Exporter(notify=self._emit)
        self.transcriber = subtitles.Transcriber(notify=self._emit)
        self.analyser = faces.Analyser(notify=self._emit)
        self.fun = fun.Generator(notify=self._emit, library=self.library)
        self.detourer = detour.Detourer(notify=self._emit)
        self._voices: set = set()
        self._autosave_lock = threading.Lock()

    # --- liaison avec la fenêtre -------------------------------------------------------------
    def _attach(self, window, server) -> None:
        self._window = window
        self._server = server

    def _emit(self, event: str, data) -> None:
        w = self._window
        if w is None:
            return
        try:
            w.evaluate_js(f"window.clapEvent && window.clapEvent({json.dumps(event)}, "
                          f"{json.dumps(data, ensure_ascii=False)})")
        except Exception:  # noqa: BLE001 - fenêtre fermée
            pass

    def _on_loaded(self) -> None:
        """Glisser-déposer depuis l'Explorateur : pywebview donne le chemin complet des fichiers."""
        try:
            from webview.dom import DOMEventHandler

            def on_drop(e):
                files = ((e or {}).get("dataTransfer") or {}).get("files") or []
                paths = [f.get("pywebviewFullPath") for f in files if f.get("pywebviewFullPath")]
                if paths:
                    self._emit("dropped", self.import_paths(paths))

            self._window.dom.document.events.drop += DOMEventHandler(on_drop, True, True)
        except Exception:  # noqa: BLE001 - ancienne version de pywebview : bouton Importer seul
            pass

    # --- état général ------------------------------------------------------------------------
    def get_state(self) -> dict:
        auto = None
        f = tools.data_dir() / "autosave.clap"
        if f.exists():
            try:
                auto = self._reopen(project.load(f))
            except ValueError:
                auto = None
        return {"app": APP, "version": __version__, "base": self._server.base if self._server else "",
                "ffmpeg": tools.ready(), "windows": os.name == "nt", "autosave": auto,
                "video_formats": sorted(VIDEO_FORMATS), "audio_formats": sorted(AUDIO_FORMATS)}

    def install_ffmpeg(self) -> bool:
        ffmpeg_setup.install_async(self._emit)
        return True

    # --- médias ------------------------------------------------------------------------------
    def pick_files(self) -> dict:
        paths = self._window.create_file_dialog(_dialog("OPEN"), allow_multiple=True,
                                                file_types=MEDIA_TYPES)
        return self.import_paths(list(paths or []))

    def import_paths(self, paths: list[str]) -> dict:
        added, errors = [], []
        for p in paths:
            if Path(p).is_dir():
                paths.extend(str(x) for x in sorted(Path(p).iterdir())
                             if x.suffix.lower() in media.SUPPORTED_EXT)
                continue
            if Path(p).suffix.lower() == ".clap":
                errors.append({"name": Path(p).name, "message": "C'est un projet : utilise « Ouvrir »."})
                continue
            try:
                added.append(self.library.add(p))
            except media.MediaError as e:
                errors.append({"name": Path(p).name, "message": str(e)})
        return {"added": added, "errors": errors}

    def _reopen(self, proj: dict) -> dict:
        """Ré-enregistre les médias d'un projet et signale ceux qui ont disparu."""
        for m in proj["media"]:
            m["missing"] = not Path(m["path"]).is_file()
            self.library.register(m)
            if not m["missing"]:
                m["thumb"] = media.thumb_path(m["id"]).exists()
                m["wave"] = media.wave_path(m["id"]).exists()
                m["proxy_ready"] = media.proxy_path(m["id"], m["kind"]).exists()
                if not (m["thumb"] or not m["has_video"]) or (m.get("needs_proxy") and not m["proxy_ready"]) \
                        or (m["has_audio"] and not m["wave"]):
                    threading.Thread(target=self.library._prepare, args=(dict(m),), daemon=True).start()
        return proj

    def relink(self, media_id: str) -> dict | None:
        """Retrouver un fichier déplacé : l'utilisateur le désigne, on garde le même identifiant."""
        old = self.library.items.get(media_id)
        paths = self._window.create_file_dialog(_dialog("OPEN"), file_types=MEDIA_TYPES)
        if not paths or not old:
            return None
        info = media.probe(paths[0])
        info["id"] = media_id
        info["missing"] = False
        self.library.register(info)
        threading.Thread(target=self.library._prepare, args=(dict(info),), daemon=True).start()
        return info

    # --- projets -----------------------------------------------------------------------------
    def autosave(self, proj: dict) -> None:
        with self._autosave_lock:
            try:
                project.save(project.normalize(proj), tools.data_dir() / "autosave.clap")
            except (OSError, ValueError):
                pass

    def save_project(self, proj: dict, path: str | None = None, save_as: bool = False) -> str | None:
        if not path or save_as:
            res = self._window.create_file_dialog(_dialog("SAVE"), save_filename="Mon montage.clap",
                                                  file_types=PROJECT_TYPES)
            if not res:
                return None
            path = res if isinstance(res, str) else res[0]
            if not path.lower().endswith(".clap"):
                path += ".clap"
        project.save(project.normalize(proj), path)
        return path

    def open_project(self) -> dict | None:
        res = self._window.create_file_dialog(_dialog("OPEN"), file_types=PROJECT_TYPES)
        if not res:
            return None
        path = res[0]
        try:
            return {"path": path, "project": self._reopen(project.load(path))}
        except ValueError as e:
            return {"error": str(e)}

    # --- export ------------------------------------------------------------------------------
    def choose_export_path(self, fmt: str, name: str = "") -> str | None:
        base = (name or "Mon montage").removesuffix(".clap")
        res = self._window.create_file_dialog(_dialog("SAVE"), save_filename=f"{base}.{fmt}",
                                              file_types=(f"{fmt.upper()} (*.{fmt})",))
        if not res:
            return None
        path = res if isinstance(res, str) else res[0]
        if not path.lower().endswith("." + fmt):
            path += "." + fmt
        return path

    def export_start(self, proj: dict, out_path: str, opts: dict) -> dict:
        try:
            self.exporter.start(project.normalize(proj), out_path, kind=opts.get("kind", "video"),
                                fmt=opts.get("format", "mp4"), resolution=opts.get("resolution", "source"),
                                quality=opts.get("quality", "normale"))
            return {"ok": True}
        except (ExportError, ValueError) as e:
            return {"ok": False, "message": str(e)}

    def export_cancel(self) -> None:
        self.exporter.cancel()

    # --- sous-titres (Whisper) -------------------------------------------------------------
    def subtitles_status(self) -> dict:
        return subtitles.status()

    def subtitles_start(self, proj: dict, model: str, language: str, with_music: bool) -> dict:
        try:
            self.transcriber.start(project.normalize(proj), model, language, bool(with_music))
            return {"ok": True}
        except (subtitles.SubtitleError, ValueError) as e:
            return {"ok": False, "message": str(e)}

    def subtitles_cancel(self) -> None:
        self.transcriber.cancel()

    def subtitles_build(self, words: list, style: str, opts: dict) -> list:
        return subtitles.build_texts(words, style, opts)

    # --- anonymisation : visages et voix -----------------------------------------------------
    def faces_status(self) -> dict:
        return {"ready": faces.engine_ready()}

    def faces_analyse(self, media_id: str) -> dict:
        info = self.library.items.get(media_id)
        if not info:
            return {"ok": False, "message": "Média inconnu."}
        try:
            self.analyser.start(dict(info))
            return {"ok": True}
        except faces.FaceError as e:
            return {"ok": False, "message": str(e)}

    def faces_follow(self, media_id: str) -> list:
        """Trajet du cadre qui suit le visage principal (après l'analyse des visages)."""
        info = self.library.items.get(media_id)
        f = faces.cache_path(media_id)
        if not info or not f.exists():
            return []
        res = json.loads(f.read_text(encoding="utf-8"))
        return faces.follow_path(res.get("tracks") or [], float(info.get("duration") or 0), info.get("kind") == "image")

    def faces_cancel(self) -> None:
        self.analyser.cancel()

    # --- superpositions : retrait du fond --------------------------------------------------------
    def detour_request(self, media_id: str, bg: dict) -> dict | None:
        """Prépare (en arrière-plan) l'aperçu transparent d'un média ; dit s'il est déjà prêt."""
        info = self.library.items.get(media_id)
        if not info or not isinstance(bg, dict):
            return None
        key = detour.key_of(bg)
        if not key:
            return {"key": "", "ready": True}
        return {"key": key, "ready": self.detourer.request(dict(info), bg)}

    def detour_pick_color(self, media_id: str) -> str:
        info = self.library.items.get(media_id)
        return detour.pick_color(info) if info else "#00ff00"

    def voice_preview(self, media_id: str, voice: str) -> dict:
        """Prépare (en arrière-plan) le son « voix robot » d'un média pour l'aperçu."""
        info = self.library.items.get(media_id)
        if not info or not info.get("has_audio"):
            return {"ready": False}
        if media.voice_path(media_id, voice).exists():
            return {"ready": True}
        key = (media_id, voice)
        if key not in self._voices:
            self._voices.add(key)

            def run():
                ok = bool(media.make_voice(dict(info), voice))
                self._voices.discard(key)
                self._emit("voice", {"media": media_id, "voice": voice, "ready": ok})
            threading.Thread(target=run, daemon=True).start()
        return {"ready": False}

    # --- mode fun ---------------------------------------------------------------------------
    def fun_status(self) -> dict:
        return fun.status()

    def fun_generate(self, text: str, voice: str, ambiance: bool, genre: str = "sordide") -> dict:
        try:
            self.fun.start(text, voice, bool(ambiance), genre)
            return {"ok": True}
        except fun.FunError as e:
            return {"ok": False, "message": str(e)}

    def fun_cancel(self) -> None:
        self.fun.cancel()

    def show_in_folder(self, path: str) -> None:
        if os.name == "nt":
            subprocess.Popen(["explorer", "/select,", os.path.normpath(path)])
        elif sys.platform == "darwin":
            subprocess.Popen(["open", "-R", path])
        else:
            subprocess.Popen(["xdg-open", str(Path(path).parent)])

    def open_file(self, path: str) -> None:
        if os.name == "nt":
            os.startfile(path)  # noqa: S606
        else:
            subprocess.Popen(["xdg-open", path])
