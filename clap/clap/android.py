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


def fast_cpu(cpuinfo: str = "/proc/cpuinfo") -> bool:
    """Processeur ARM récent (≈ 2019 et après) : calcul en demi-précision et produit scalaire
    8 bits, qu'utilise la version rapide de Whisper. Tous les cœurs doivent les avoir."""
    try:
        text = Path(cpuinfo).read_text(errors="replace")
    except OSError:
        return False
    feats = [set(line.split(":", 1)[1].split()) for line in text.splitlines()
             if line.lower().startswith("features")]
    return bool(feats) and all({"asimddp", "asimdhp"} <= f for f in feats)


def setup(files_dir: str, native_dir: str, font: str = "") -> Path:
    """Variables d'environnement lues par le reste de Clap. À appeler avant tout import de Clap."""
    data = Path(files_dir) / "clap"
    data.mkdir(parents=True, exist_ok=True)
    bindir = data / "bin"
    bindir.mkdir(exist_ok=True)
    nd = Path(native_dir)
    whisper = "libwhisper-cli-rapide.so" if fast_cpu() and (nd / "libwhisper-cli-rapide.so").is_file() \
        else "libwhisper-cli.so"
    for exe, lib in (("ffmpeg", "libffmpeg.so"), ("ffprobe", "libffprobe.so"), ("whisper-cli", whisper)):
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
    font = font or str(Path(__file__).resolve().parent / "ui" / "fonts" / "texte.ttf")
    if Path(font).is_file():  # même police dans l'aperçu (CSS) et à l'export (drawtext)
        os.environ["CLAP_FONT"] = font
    return data


def start(files_dir: str, native_dir: str, font: str = "") -> str:
    """Démarre Clap ; renvoie l'adresse de l'interface pour la WebView."""
    global _api, _url
    if _api is not None:  # activité recréée : le serveur tourne déjà
        return _url
    setup(files_dir, native_dir, font)
    from .server import MediaServer
    api = AndroidApi()
    server = MediaServer(Path(__file__).resolve().parent / "ui", api.library)
    server.api = api
    api._attach(None, server)
    server.start()
    _api = api
    _url = f"{server.base}/ui/index.html"
    return _url


_api = None
_url = ""


def selftest(input_dir: str, files_dir: str, native_dir: str) -> int:
    """Auto-test sur un vrai Android (lancé par la CI sur un émulateur).

    input_dir contient visage.mp4 (une personne qui bouge) et parole.wav (une phrase dite).
    Le résultat est écrit dans <files_dir>/selftest.json (lisible avec « adb shell run-as »).
    """
    import json
    import traceback
    setup(files_dir, native_dir)
    res: dict = {"ok": False}
    out = Path(files_dir) / "selftest.json"

    def check(name, fn):
        t0 = time.time()
        try:
            res[name] = fn()
        except Exception:  # noqa: BLE001
            res[name] = {"erreur": traceback.format_exc()[-1500:]}
        res[name + "_s"] = round(time.time() - t0, 1)
        out.write_text(json.dumps(res, indent=1, ensure_ascii=False), encoding="utf-8")

    from . import detour, export, faces, fun, media, project, subtitles, tools
    src = Path(input_dir)

    def outils():
        enc = tools.run([tools.ffmpeg(), "-hide_banner", "-encoders"]).stdout.decode()
        flt = tools.run([tools.ffmpeg(), "-hide_banner", "-filters"]).stdout.decode()
        need = ["libx264", "libvpx-vp9", "libopus", "libmp3lame", "aac", "flac"]
        r = {k: k in enc for k in need}
        r["drawtext"] = " drawtext " in flt
        r["ffprobe"] = tools.run([tools.ffprobe(), "-version"]).returncode == 0
        r["whisper"] = bool(subtitles.find_cli())
        r["ok"] = all(r.values())
        return r
    check("outils", outils)

    def visages():
        info = media.probe(str(src / "visage.mp4"))
        a = faces.analyse(info, lambda *x: None)
        p = project.empty()
        p["media"] = [info]
        p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": info["duration"],
                       "blur": {"tracks": a["tracks"], "margin": 0.35}, "voice": "grave"}]
        p["texts"] = [{"id": "t", "text": "Clap sur Android", "start": 0, "end": 2, "size": 48}]
        dest = Path(files_dir) / "selftest-export.mp4"
        args, _ = export.build_command(p, str(dest), quality="rapide", workdir=str(Path(files_dir) / "selftest-w"))
        r = tools.run(args, timeout=None)
        ok = r.returncode == 0 and dest.exists() and dest.stat().st_size > 1000
        return {"pistes": len(a["tracks"]), "export": ok, "ok": ok and len(a["tracks"]) >= 1,
                **({} if ok else {"stderr": r.stderr.decode("utf-8", "replace")[-800:]})}
    check("visages", visages)

    def camescope_et_musiques():  # sources générées dans FFmpeg (sans « lavfi » sur Android)
        from . import fun
        info = media.probe(str(src / "visage.mp4"))
        p = project.empty()
        p["media"] = [info]
        p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": min(3.0, info["duration"])}]
        p["cam"] = {"on": True, "jour": "1996-08-14", "heure": "15:42"}
        dest = Path(files_dir) / "selftest-camescope.mp4"
        args, _ = export.build_command(p, str(dest), quality="rapide", workdir=str(Path(files_dir) / "selftest-w"))
        r = tools.run(args, timeout=None)
        cam = r.returncode == 0 and dest.exists() and dest.stat().st_size > 1000
        res = {"camescope": cam, **({} if cam else {"stderr": r.stderr.decode("utf-8", "replace")[-800:]})}
        for genre in ("sordide", "docu", "scratch"):
            out = Path(files_dir) / f"selftest-musique-{genre}.wav"
            try:
                fun.make_music(genre, 4, out)
                res[genre] = out.exists() and out.stat().st_size > 1000
            except Exception as e:  # noqa: BLE001
                res[genre] = False
                res[genre + "_erreur"] = str(e)
        res["ok"] = all(res[k] for k in ("camescope", "sordide", "docu", "scratch"))
        return res
    check("camescope_et_musiques", camescope_et_musiques)

    def detourage():
        img = Path(files_dir) / "selftest-image.png"
        tools.run([tools.ffmpeg(), "-v", "error", "-y", "-ss", "1", "-i", str(src / "visage.mp4"),
                   "-frames:v", "1", str(img)])
        info = media.probe(str(img))
        prev = detour.make_preview(info, {"mode": "ia"}, lambda *x: None)
        # une partie transparente (le fond), une partie opaque (la personne)
        r = tools.run([tools.ffmpeg(), "-v", "error", "-i", str(prev), "-vf", "scale=16:16,format=rgba",
                       "-f", "rawvideo", "-"])
        alpha = r.stdout[3::4]
        fond, sujet = sum(a < 50 for a in alpha) / 256, sum(a > 200 for a in alpha) / 256
        return {"fond": round(fond, 2), "sujet": round(sujet, 2), "ok": fond > 0.1 and sujet > 0.05}
    check("detourage", detourage)

    def sous_titres():
        info = media.probe(str(src / "parole.wav"))
        p = project.empty()
        p["media"] = [info]
        p["music"] = [{"id": "m", "media": info["id"], "start": 0, "in": 0, "out": info["duration"]}]
        got: list = []
        t0 = time.time()

        def note(e, d):  # suivi dans le journal (logcat « python.stdout »)
            got.append(d)
            msg = d.get("text") or d.get("message") or d.get("state")
            if not got[:-1] or msg != (got[-2].get("text") or got[-2].get("message") or got[-2].get("state")):
                print(f"[sous-titres {time.time() - t0:6.1f} s] {msg}", flush=True)
        t = subtitles.Transcriber(notify=note)
        t.start(p, "tiny", "fr", True)
        while t.busy and time.time() - t0 < 480:
            time.sleep(0.5)
        if t.busy:  # bloqué : on le dit plutôt que d'attendre sans fin
            t.cancel()
            return {"etat": "bloqué", "derniere_etape": got[-1] if got else None, **t.info, "ok": False}
        last = got[-1] if got else {}
        ws = last.get("words", [])
        words = [w.get("text") for w in ws]
        # parole.wav commence par 3 s de silence : le 1er mot doit rester calé après, même quand
        # le détecteur de voix fait sauter ce silence à Whisper.
        debut = ws[0]["start"] if ws else None
        return {"etat": last.get("state"), "message": last.get("message"), "mots": words[:30],
                "debut": debut, **t.info, "programme": os.path.realpath(subtitles.find_cli() or ""),
                "ok": last.get("state") == "done" and len(words) >= 3 and debut is not None
                and 2.3 <= debut <= 4.5}
    check("sous_titres", sous_titres)

    def mesure_whisper():  # temps de Whisper avec et sans détecteur de voix (diagnostic)
        import glob
        import subprocess
        wd = subtitles.whisper_dir()
        wav = next(iter(glob.glob(str(wd / "travail" / "*.wav"))), None)
        if not wav:
            from . import tools
            wav = str(wd / "mesure.wav")
            tools.run([tools.ffmpeg(), "-y", "-i", str(src / "parole.wav"), "-ar", "16000", "-ac", "1", wav])
        out = {}
        base = [subtitles.find_cli(), "-m", str(subtitles.model_path("tiny")), "-f", wav, "-l", "fr",
                "-t", str(subtitles.whisper_threads())]
        vad = ["--vad", "-vm", str(subtitles.vad_path())]
        for nom, cmd in (("sans_vad", base), ("avec_vad", base + vad)):
            t0 = time.time()
            r = subprocess.run(cmd, capture_output=True, timeout=600)
            err = r.stderr.decode("utf-8", "replace")
            out[nom] = {"s": round(time.time() - t0, 1), "code": r.returncode,
                        "temps": [l.split(":", 1)[1].strip() for l in err.splitlines()
                                  if "time =" in l or "vad time" in l or "system_info" in l][:12]}
        out["ok"] = True
        return out
    check("mesure_whisper", mesure_whisper)

    def travaux():  # notification de progression et service qui garde Clap en vie
        h = host()
        _work.update("export", {"state": "progress", "progress": 0.3, "text": "Test de la notification"})
        t0 = time.time()
        while not h.workActive() and time.time() - t0 < 10:
            time.sleep(0.2)
        demarre = bool(h.workActive())
        _work.update("subs", {"state": "progress", "progress": 0.42, "text": "Reconnaissance de la parole… 42 %"})
        print("CLAP NOTIFICATION AFFICHEE", flush=True)  # la CI ouvre le volet et fait une capture
        time.sleep(15)
        _work.update("subs", {"state": "cancelled"})
        _work.update("export", {"state": "done", "path": "/test/essai.mp4"})
        t0 = time.time()
        while h.workActive() and time.time() - t0 < 10:
            time.sleep(0.2)
        arrete = not h.workActive()
        return {"demarre": demarre, "arrete": arrete, "ok": demarre and arrete}
    check("travaux", travaux)

    def arriere_plan():
        """Long export et longue transcription pendant que Clap est en arrière-plan, écran éteint
        et téléphone en veille profonde (la CI appuie sur Accueil, éteint l'écran et force la veille
        dès qu'elle voit « CLAP ARRIERE PLAN DEBUT »)."""
        t_start = time.time()

        def log(msg):
            print(f"CLAP AP [{time.time() - t_start:6.1f} s] {msg}", flush=True)
        log("création de l'API")
        a = AndroidApi()
        log("API prête")
        seen: list = []
        orig = _work.update

        def spy(event, data):
            seen.append((event, data.get("state")))
            orig(event, data)
        _work.update = spy
        try:
            fd = Path(files_dir)
            vid, wav = fd / "selftest-long.mp4", fd / "selftest-long.wav"
            log("fabrication de la vidéo de test")
            mk = tools.run([tools.ffmpeg(), "-v", "error", "-y", "-filter_complex",
                            "testsrc2=s=640x360:r=25:d=90[v];sine=f=330:d=90:r=48000[a]",
                            "-map", "[v]", "-map", "[a]", "-c:v", "libx264", "-preset", "ultrafast",
                            "-c:a", "aac", str(vid)], timeout=300)
            log(f"vidéo : code {mk.returncode} {mk.stderr.decode('utf-8', 'replace')[-300:]}")
            mk2 = tools.run([tools.ffmpeg(), "-v", "error", "-y", "-stream_loop", "17", "-i",
                             str(src / "parole.wav"), "-ar", "16000", "-ac", "1", str(wav)], timeout=120)
            log(f"son : code {mk2.returncode} {mk2.stderr.decode('utf-8', 'replace')[-300:]}")
            if mk.returncode or mk2.returncode:
                return {"ok": False, "message": "fichiers de test impossibles à créer"}
            pv, pa = project.empty(), project.empty()
            pv["media"] = [media.probe(str(vid))]
            pv["clips"] = [{"id": "1", "media": pv["media"][0]["id"], "in": 0, "out": 90}]
            pv["cam"] = {"on": True}
            pa["media"] = [media.probe(str(wav))]
            pa["music"] = [{"id": "m", "media": pa["media"][0]["id"], "start": 0}]
            # Comme un vrai clic : travaux lancés Clap à l'écran, puis la CI le met en arrière-plan.
            t0 = time.time()
            r1 = a.export_start(pv, str(fd / "selftest-arriere-plan.mp4"), {"quality": "normale", "resolution": "720"})
            r2 = a.subtitles_start(pa, "tiny", "fr", True)
            log(f"travaux lancés : {r1} {r2}, service {host().workActive()}")
            print("CLAP ARRIERE PLAN DEBUT", flush=True)
            if not (r1.get("ok") and r2.get("ok")):
                return {"ok": False, "export": r1, "sous_titres": r2}
            service = False
            fin: dict = {}
            while len(fin) < 2 and time.time() - t0 < 900:
                time.sleep(2)
                service = service or bool(host().workActive())
                for ev, st in seen:
                    if ev in ("export", "subs") and st in ("done", "error", "cancelled") and ev not in fin:
                        fin[ev] = (st, round(time.time() - t0, 1))
                        log(f"{ev} : {st}")
                if int(time.time() - t0) % 30 < 2:
                    log(f"en cours… service {host().workActive()}, {len(seen)} événements")
            print("CLAP ARRIERE PLAN FIN", flush=True)
            ok = fin.get("export", ("",))[0] == "done" and fin.get("subs", ("",))[0] == "done"
            return {"ok": ok and service, "service_vu": service, "fin": fin,
                    "evenements": len(seen)}
        finally:
            _work.update = orig
    check("arriere_plan", arriere_plan)

    def voix_en_ligne():  # facultatif : dépend du réseau de l'émulateur
        d = fun.synthesize("Bonjour, ceci est un essai.", "henri", Path(files_dir) / "selftest-voix.wav")
        return {"duree": d, "ok": d > 0.5}
    check("voix_en_ligne", voix_en_ligne)

    res["ok"] = all(isinstance(res.get(k), dict) and res[k].get("ok") for k in ("outils", "visages", "camescope_et_musiques", "detourage", "sous_titres", "travaux",
                                    "arriere_plan"))
    out.write_text(json.dumps(res, indent=1, ensure_ascii=False), encoding="utf-8")
    return 0 if res["ok"] else 1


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


WORK_TITLES = {"subs": "Sous-titres automatiques", "fun": "Mode fun", "export": "Export",
               "faces": "Recherche des visages", "detour": "Détourage"}


def _done_text(event: str, data: dict) -> str:
    if event == "subs":
        n = len(data.get("words") or [])
        return f"{n} mots reconnus : ouvre Clap pour ajouter les sous-titres" if n else "Aucune parole reconnue"
    if event == "export":
        return "Enregistré : " + Path(str(data.get("path") or "")).name
    if event == "fun":
        return "C'est prêt : ouvre Clap pour le voir"
    if event == "faces":
        n = len((data.get("result") or {}).get("tracks") or [])
        return f"{n} visage(s) trouvé(s)" if n else "Aucun visage trouvé"
    return "Terminé"


class WorkNotifier:
    """Travaux longs (sous-titres, mode fun, export…) : notification de progression, pour qu'ils
    continuent quand on quitte Clap. Le service Android garde l'appli en vie tant qu'il y en a."""

    def __init__(self):
        self._last: dict = {}

    def begin(self, event: str) -> None:
        """Au clic (Clap encore à l'écran) : lance tout de suite le service et sa notification.
        Android refuse de le démarrer plus tard si l'on a déjà quitté Clap."""
        title = WORK_TITLES.get(event)
        if title:
            self._last[event] = ((0, "Démarrage…"), time.time())
            host().workProgress(event, title, "Démarrage…", -1.0)

    def abort(self, event: str) -> None:
        """Le travail n'a pas pu démarrer : on retire sa notification."""
        self._last.pop(event, None)
        if event in WORK_TITLES:
            host().workDone(event, WORK_TITLES[event], "", False)

    def update(self, event: str, data: dict) -> None:
        title = WORK_TITLES.get(event)
        state = data.get("state")
        if not title or not state:
            return
        h = host()
        if state == "progress":
            frac = data.get("progress")
            frac = -1.0 if frac is None else max(0.0, min(1.0, float(frac)))
            text = str(data.get("text") or "En cours…")
            key = (round(frac * 100), text)
            now = time.time()
            last = self._last.get(event)
            if last and (last[0] == key or now - last[1] < 0.7) and frac < 1:
                return  # au plus ~1 mise à jour par seconde : Android limite les notifications
            self._last[event] = (key, now)
            h.workProgress(event, title, text, frac)
        elif state in ("done", "error", "cancelled", "ready"):
            self._last.pop(event, None)
            if state == "done":
                h.workDone(event, title, _done_text(event, data), True)
            elif state == "error":
                h.workDone(event, title, "Échec : " + str(data.get("message") or "erreur"), False)
            else:
                h.workDone(event, title, "", False)


_work = WorkNotifier()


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
            if isinstance(data, dict):
                try:
                    _work.update(event, data)
                except Exception:  # noqa: BLE001 - la notification ne doit jamais gêner le travail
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

        def pick_photos(self) -> dict:
            """Import depuis Google Photos (copie locale des éléments qui ne sont que dans le cloud)."""
            return self.import_paths(self._pick("photos"))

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

        # Travaux longs : service de premier plan démarré dès le clic (voir WorkNotifier.begin).
        def _with_service(self, event: str, start):
            try:
                _work.begin(event)
            except Exception:  # noqa: BLE001
                pass
            try:
                res = start()
            except Exception:
                _work.abort(event)
                raise
            if isinstance(res, dict) and not res.get("ok"):
                _work.abort(event)
            return res

        def export_start(self, proj, out_path, opts):
            base = super()
            return self._with_service("export", lambda: base.export_start(proj, out_path, opts))

        def subtitles_start(self, proj, model, language, with_music):
            base = super()
            return self._with_service("subs", lambda: base.subtitles_start(proj, model, language, with_music))

        def fun_generate(self, text, voice, ambiance, genre="sordide"):
            base = super()
            return self._with_service("fun", lambda: base.fun_generate(text, voice, ambiance, genre))

        def faces_analyse(self, media_id):
            base = super()
            return self._with_service("faces", lambda: base.faces_analyse(media_id))

        def background_status(self) -> dict:
            """Travail interrompu au dernier lancement (et pourquoi), réglages d'arrière-plan."""
            import json as _json
            return _json.loads(str(host().backgroundStatus()))

        def background_settings(self) -> None:
            host().openBackgroundSettings()

        def install_ffmpeg(self) -> bool:
            return True

    return AndroidApi


def AndroidApi():  # noqa: N802 - la classe n'est créée qu'une fois l'environnement prêt
    return _make_api_class()()
