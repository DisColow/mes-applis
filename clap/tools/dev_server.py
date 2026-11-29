"""Lance Clap dans un navigateur, sans fenêtre pywebview (développement, captures d'écran).

    python tools/dev_server.py [fichiers à importer…]

Affiche l'adresse à ouvrir. Les boîtes de dialogue « Enregistrer » écrivent dans le dossier
CLAP_DEV_OUT (par défaut : le dossier temporaire).
"""

import os
import sys
import tempfile
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from clap.api import Api  # noqa: E402
from clap.server import MediaServer  # noqa: E402


class FakeWindow:
    def evaluate_js(self, code):
        pass

    def create_file_dialog(self, kind, save_filename="", **kw):
        if save_filename:
            return str(Path(os.environ.get("CLAP_DEV_OUT", tempfile.gettempdir())) / save_filename)
        return None


class DevApi(Api):
    def __init__(self):
        super().__init__()
        self.queue = []

    def _emit(self, event, data):
        self.queue.append([event, data])

    def _events(self):
        out, self.queue = self.queue, []
        return out


def main():
    api = DevApi()
    server = MediaServer(ROOT / "clap" / "ui", api.library)
    server.api = api
    api._attach(FakeWindow(), server)
    server.start()
    if len(sys.argv) > 1:
        api.import_paths(sys.argv[1:])
    print(f"{server.base}/ui/index.html", flush=True)
    while True:
        time.sleep(3600)


if __name__ == "__main__":
    main()
