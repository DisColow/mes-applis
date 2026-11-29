"""Fenêtre de Clap : l'interface HTML (dossier ui/) dans une fenêtre Windows native.

pywebview utilise le moteur d'Edge (WebView2), déjà présent sur Windows 10 et 11.
"""

from __future__ import annotations

import sys
from pathlib import Path

from . import APP
from .api import Api
from .server import MediaServer


def base_dir() -> Path:
    return Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent.parent))  # exe PyInstaller


def ui_dir() -> Path:
    return base_dir() / "clap" / "ui"


def main() -> None:
    if "--selftest" in sys.argv:
        from .selftest import run
        i = sys.argv.index("--selftest")
        sys.exit(run(sys.argv[i + 1], sys.argv[i + 2]))
    import webview

    api = Api()
    server = MediaServer(ui_dir(), api.library)
    server.start()
    window = webview.create_window(APP, f"{server.base}/ui/index.html", js_api=api,
                                   width=1360, height=860, min_size=(980, 640),
                                   background_color="#111318")
    api._attach(window, server)
    window.events.loaded += api._on_loaded
    window.events.closed += api.export_cancel
    window.events.closed += api.subtitles_cancel
    icon = base_dir() / "assets" / "clap.ico"
    webview.start(debug="--debug" in sys.argv, icon=str(icon) if icon.exists() else None,
                  private_mode=False)
