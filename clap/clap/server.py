"""Petit serveur web local (127.0.0.1 seulement) pour l'interface et les médias.

Le lecteur vidéo de la fenêtre lit les fichiers par morceaux (requêtes « Range »), ce qui
permet de se déplacer instantanément dans une longue vidéo sans la charger en entier.
L'adresse contient un jeton aléatoire : les autres programmes de l'ordinateur ne peuvent pas
lire les fichiers par ce biais.
"""

from __future__ import annotations

import json
import mimetypes
import re
import secrets
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote, urlparse

from . import detour, media as media_mod

CHUNK = 256 * 1024
mimetypes.add_type("video/mp4", ".m4v")
mimetypes.add_type("audio/mp4", ".m4a")
mimetypes.add_type("video/x-matroska", ".mkv")
mimetypes.add_type("audio/flac", ".flac")
mimetypes.add_type("audio/ogg", ".opus")
mimetypes.add_type("text/javascript", ".js")
mimetypes.add_type("video/webm", ".webm")


class MediaServer:
    def __init__(self, ui_dir: Path, library: media_mod.Library):
        self.ui_dir = Path(ui_dir)
        self.library = library
        self.token = secrets.token_urlsafe(12)
        self.api = None  # mode navigateur (développement) : fonctions de l'Api appelables en POST
        server = self

        class Handler(BaseHTTPRequestHandler):
            protocol_version = "HTTP/1.1"

            def log_message(self, *a):  # silencieux
                pass

            def do_GET(self):
                server._handle(self, head=False)

            def do_HEAD(self):
                server._handle(self, head=True)

            def do_POST(self):
                server._handle_api(self)

        self.httpd = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        self.httpd.daemon_threads = True
        self.port = self.httpd.server_address[1]

    @property
    def base(self) -> str:
        return f"http://127.0.0.1:{self.port}/{self.token}"

    def start(self) -> None:
        threading.Thread(target=self.httpd.serve_forever, daemon=True).start()

    def stop(self) -> None:
        self.httpd.shutdown()

    def _handle_api(self, h: BaseHTTPRequestHandler) -> None:
        parts = urlparse(h.path).path.strip("/").split("/")
        ok = self.api is not None and len(parts) == 3 and parts[0] == self.token and parts[1] == "api"
        fn = getattr(self.api, parts[2], None) if ok and not parts[2].startswith("__") else None
        if fn is None or not callable(fn):
            h.send_response(404)
            h.send_header("Content-Length", "0")
            h.end_headers()
            return
        n = int(h.headers.get("Content-Length") or 0)
        args = json.loads(h.rfile.read(n) or b"[]")
        try:
            body = json.dumps(fn(*args), ensure_ascii=False).encode("utf-8")
            status = 200
        except Exception as e:  # noqa: BLE001
            body = json.dumps({"error": str(e)}).encode("utf-8")
            status = 500
        h.send_response(status)
        h.send_header("Content-Type", "application/json")
        h.send_header("Content-Length", str(len(body)))
        h.end_headers()
        h.wfile.write(body)

    def _resolve(self, path: str) -> Path | None:
        parts = path.lstrip("/").split("/")
        if len(parts) < 3 or parts[0] != self.token:
            return None
        kind, rest = parts[1], "/".join(parts[2:])
        if kind == "ui":
            p = (self.ui_dir / rest).resolve()
            return p if self.ui_dir.resolve() in p.parents and p.is_file() else None
        mid = re.sub(r"\..*$", "", rest)
        if mid not in self.library.items:
            return None
        if kind == "m":
            return self.library.playable_file(mid)
        if kind == "t":
            p = media_mod.thumb_path(mid)
        elif kind == "w":
            p = media_mod.wave_path(mid)
        elif kind == "r":  # voix robot (aperçu) : /r/<id>.<voix>
            parts_v = rest.split(".")
            p = media_mod.voice_path(mid, parts_v[1]) if len(parts_v) > 1 and parts_v[1].isalpha() else Path("")
        elif kind == "d":  # copie détourée (fond transparent) : /d/<id>.<clé>
            parts_d = rest.split(".")
            key = parts_d[1] if len(parts_d) > 1 and parts_d[1].isalnum() else ""
            p = detour.preview_path(self.library.items[mid], key) if key else Path("")
        elif kind == "i":  # image d'origine (aperçu des photos)
            p = Path(self.library.items[mid]["path"])
        else:
            return None
        return p if p.is_file() else None

    def _handle(self, h: BaseHTTPRequestHandler, head: bool) -> None:
        path = unquote(urlparse(h.path).path)
        f = self._resolve(path)
        if f is None or not f.is_file():
            h.send_response(404)
            h.send_header("Content-Length", "0")
            h.end_headers()
            return
        size = f.stat().st_size
        ctype = mimetypes.guess_type(f.name)[0] or "application/octet-stream"
        start, end = 0, size - 1
        rng = h.headers.get("Range")
        status = 200
        if rng:
            m = re.match(r"bytes=(\d*)-(\d*)", rng)
            if m:
                if m.group(1):
                    start = int(m.group(1))
                    if m.group(2):
                        end = min(int(m.group(2)), size - 1)
                elif m.group(2):  # « les N derniers octets »
                    start = max(0, size - int(m.group(2)))
                if start > end or start >= size:
                    h.send_response(416)
                    h.send_header("Content-Range", f"bytes */{size}")
                    h.send_header("Content-Length", "0")
                    h.end_headers()
                    return
                status = 206
        length = end - start + 1
        h.send_response(status)
        h.send_header("Content-Type", ctype)
        h.send_header("Accept-Ranges", "bytes")
        h.send_header("Content-Length", str(length))
        h.send_header("Cache-Control", "no-cache" if path.split("/")[2] == "ui" else "max-age=3600")
        if status == 206:
            h.send_header("Content-Range", f"bytes {start}-{end}/{size}")
        h.end_headers()
        if head:
            return
        try:
            with open(f, "rb") as fh:
                fh.seek(start)
                left = length
                while left > 0:
                    buf = fh.read(min(CHUNK, left))
                    if not buf:
                        break
                    h.wfile.write(buf)
                    left -= len(buf)
        except (ConnectionError, OSError):
            pass  # le lecteur a interrompu la lecture (saut ailleurs dans la vidéo)
