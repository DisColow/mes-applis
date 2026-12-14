"""Clap sur Android : le même Clap (interface, export, sous-titres, visages…) dans une appli.

L'appli Android (dossier android/) embarque Python grâce à Chaquopy. Au lancement, MainActivity
appelle start() : les outils compilés pour le téléphone (FFmpeg, FFprobe, whisper-cli, fournis
comme bibliothèques natives) sont rendus accessibles, puis le serveur local de Clap démarre et la
WebView affiche l'interface, exactement comme la fenêtre Windows.

Ce qui change par rapport à Windows passe par la classe Kotlin « Host » :
- choisir des fichiers (sélecteur d'Android), ouvrir ou partager un fichier exporté ;
- la détection des visages et le détourage (OpenCV pour Android, mêmes modèles que sur Windows) ;
- les voix hors ligne du mode fun (synthèse vocale du téléphone).
Les événements (progression…) sont relevés par l'interface toutes les 300 ms (comme en mode
développement), il n'y a pas d'appel direct de Python vers la page.
"""

from __future__ import annotations

import os
import threading
import time
from pathlib import Path

_host = None


def host():
    global _host
    if _host is None:
        from java import jclass  # Chaquopy
        _host = jclass("fr.mesapplis.clap.Host")
    return _host


def _link(target: Path, link: Path) -> None:
    """Lien vers un exécutable du dossier des bibliothèques natives (seul endroit où Android
    autorise à lancer un programme)."""
    try:
        if link.is_symlink() or link.exists():
            if os.path.realpath(link) == str(target):
                return
            link.unlink()
        link.symlink_to(target)
    except OSError:
        pass


def setup(files_dir: str, native_dir: str, font: str = "") -> Path:
    """Variables d'environnement lues par le reste de Clap. À appeler avant tout import de Clap."""
    data = Path(files_dir) / "clap"
    data.mkdir(parents=True, exist_ok=True)
    bindir = data / "bin"
    bindir.mkdir(exist_ok=True)
    nd = Path(native_dir)
    for exe, lib in (("ffmpeg", "libffmpeg.so"), ("ffprobe", "libffprobe.so"), ("whisper-cli", "libwhisper-cli.so")):
        if (nd / lib).is_file():
            _link(nd / lib, bindir / exe)
    os.environ.update({
        "CLAP_ANDROID": "1",
        "CLAP_DATA_DIR": str(data),
        "CLAP_FFMPEG_DIR": str(bindir),
        "CLAP_WHISPER_DIR": str(bindir),
        "LD_LIBRARY_PATH": native_dir + (":" + os.environ["LD_LIBRARY_PATH"] if os.environ.get("LD_LIBRARY_PATH") else ""),
        "TMPDIR": str(data / "tmp"),
    })
    (data / "tmp").mkdir(exist_ok=True)
    if font:
        os.environ["CLAP_FONT"] = font
    return data


def start(files_dir: str, native_dir: str, font: str = "") -> str:
    """Démarre Clap ; renvoie l'adresse de l'interface pour la WebView."""
    setup(files_dir, native_dir, font)
    from .server import MediaServer
    api = AndroidApi()
    server = MediaServer(Path(__file__).resolve().parent / "ui", api.library)
    server.api = api
    api._attach(None, server)
    server.start()
    global _api
    _api = api
    return f"{server.base}/ui/index.html"


_api = None


def selftest(out_dir: str) -> int:
    from .selftest import run
    d = Path(out_dir)
    d.mkdir(parents=True, exist_ok=True)
    return run(str(d / "entree"), str(d / "sortie"))


# --- vision : OpenCV pour Android (Kotlin) --------------------------------------------------------
def face_detector(model: str, w: int, h: int):
    det = host().faceDetector(model, w, h)

    def detect(buf: bytes) -> list:
        r = list(det.detect(buf))
        return [tuple(float(v) for v in r[i:i + 5]) for i in range(0, len(r) - 4, 5)]
    return detect


def segmenter(model: str, w: int, h: int):
    seg = host().segmenter(model, w, h)
    return lambda buf: bytes(seg.segment(buf))


def speak(text: str, out: Path, gender: str, rate: float, pitch: float) -> None:
    if not host().speak(text, str(out), gender, float(rate), float(pitch)):
        from .fun import FunError
        raise FunError("La synthèse vocale du téléphone ne répond pas. Choisis une voix en ligne, "
                       "ou installe une voix française dans les réglages d'Android (Synthèse vocale).")


# --- les fonctions de l'interface qui diffèrent sur Android -------------------------------------------
def _unique(path: Path) -> Path:
    if not path.exists():
        return path
    for i in range(2, 1000):
        p = path.with_name(f"{path.stem} ({i}){path.suffix}")
        if not p.exists():
            return p
    return path


def _make_api_class():
    from . import media, project
    from .api import Api

    class AndroidApi(Api):
        def __init__(self):
            super().__init__()
            self._queue: list = []
            self._qlock = threading.Lock()

        # Événements : relevés par la page (pas d'appel direct de Python vers la WebView).
        def _emit(self, event, data):
            if event == "export" and isinstance(data, dict) and data.get("state") == "done" and data.get("path"):
                try:
                    host().scanFile(str(data["path"]))  # visible tout de suite dans la galerie
                except Exception:  # noqa: BLE001
                    pass
            with self._qlock:
                self._queue.append([event, data])

        def _events(self):
            with self._qlock:
                out, self._queue = self._queue, []
            return out

        def get_state(self) -> dict:
            st = super().get_state()
            st["android"] = True
            st["windows"] = False
            return st

        def _pick(self, kind: str) -> list[str]:
            return [str(p) for p in (host().pickFiles(kind) or [])]

        def pick_files(self) -> dict:
            return self.import_paths(self._pick("media"))

        def relink(self, media_id: str):
            old = self.library.items.get(media_id)
            paths = self._pick("media1")
            if not paths or not old:
                return None
            info = media.probe(paths[0])
            info["id"] = media_id
            info["missing"] = False
            self.library.register(info)
            threading.Thread(target=self.library._prepare, args=(dict(info),), daemon=True).start()
            return info

        def save_project(self, proj: dict, path: str | None = None, save_as: bool = False):
            if not path or save_as or not Path(path).parent.is_dir():
                d = Path(str(host().publicDir("projets")))
                d.mkdir(parents=True, exist_ok=True)
                path = str(_unique(d / time.strftime("Montage du %d-%m-%Y %Hh%M.clap")))
            project.save(project.normalize(proj), path)
            try:
                host().scanFile(path)
            except Exception:  # noqa: BLE001
                pass
            return path

        def open_project(self):
            paths = self._pick("projet")
            if not paths:
                return None
            try:
                return {"path": paths[0], "project": self._reopen(project.load(paths[0]))}
            except ValueError as e:
                return {"error": str(e)}

        def choose_export_path(self, fmt: str, name: str = ""):
            audio = fmt in ("mp3", "m4a", "wav", "flac")
            d = Path(str(host().publicDir("musique" if audio else "videos")))
            d.mkdir(parents=True, exist_ok=True)
            base = (name or "Mon montage").removesuffix(".clap").replace("/", "-")
            return str(_unique(d / f"{base}.{fmt}"))

        def show_in_folder(self, path: str) -> None:  # « Partager » sur Android
            host().share(path)

        def open_file(self, path: str) -> None:
            host().openFile(path)

        def install_ffmpeg(self) -> bool:
            return True

    return AndroidApi


def AndroidApi():  # noqa: N802 - la classe n'est créée qu'une fois l'environnement prêt
    return _make_api_class()()
