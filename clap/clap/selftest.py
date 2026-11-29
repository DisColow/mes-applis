"""Auto-test de l'exe compilé (lancé par la CI) : Clap.exe --selftest <vidéo avec un visage> <résultat.json>

Vérifie dans l'exe final ce qui ne peut pas l'être autrement : téléchargement et chargement
d'OpenCV, détection et suivi d'un visage, export avec le flou et la voix robot.
"""

from __future__ import annotations

import json
import sys
import tempfile
import traceback
from pathlib import Path


def run(video: str, out: str) -> int:
    res: dict = {"ok": False}
    try:
        from . import export, faces, media, project, tools
        info = media.probe(video)
        analysed = faces.analyse(info, lambda step, f, t: None)
        res["tracks"] = len(analysed["tracks"])
        p = project.empty()
        p["media"] = [info]
        p["clips"] = [{"id": "1", "media": info["id"], "in": 0, "out": info["duration"],
                       "blur": {"tracks": analysed["tracks"], "margin": 0.35}, "voice": "robot"}]
        target = Path(tempfile.mkdtemp(prefix="clap-selftest-")) / "anonyme.mp4"
        args, _ = export.build_command(p, str(target), quality="rapide",
                                       workdir=str(target.parent / "w"))
        r = tools.run(args, timeout=None)
        res["export"] = r.returncode == 0 and target.exists() and target.stat().st_size > 1000
        if not res["export"]:
            res["stderr"] = r.stderr.decode("utf-8", "replace")[-800:]
        res["ok"] = res["tracks"] >= 1 and res["export"]
    except Exception:  # noqa: BLE001
        res["error"] = traceback.format_exc()
    Path(out).write_text(json.dumps(res, indent=1), encoding="utf-8")
    return 0 if res["ok"] else 1


if __name__ == "__main__":
    sys.exit(run(sys.argv[1], sys.argv[2]))
