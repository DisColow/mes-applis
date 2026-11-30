"""Le projet de montage (fichier .clap, en JSON) : lecture, écriture, calculs de durée."""

from __future__ import annotations

import json
from pathlib import Path

FORMAT = 1
IMAGE_DEFAULT = 4.0


def empty() -> dict:
    return {"format": FORMAT, "media": [], "clips": [], "music": [], "texts": [], "overlays": []}


def clip_length(c: dict, m: dict) -> float:
    """Durée d'un élément sur la frise (après découpe et changement de vitesse)."""
    if c.get("freeze"):  # image figée d'une vidéo (mode fun)
        return max(0.1, float(c.get("hold") or 3.0))
    if m.get("kind") == "image":
        return max(0.1, float(c.get("out") or IMAGE_DEFAULT) - float(c.get("in") or 0))
    speed = float(c.get("speed") or 1.0) if m.get("kind") == "video" else 1.0
    a = float(c.get("in") or 0)
    b = float(c.get("out") if c.get("out") is not None else m.get("duration") or 0)
    return max(0.0, (b - a) / speed)


def _media(project: dict) -> dict:
    return {m["id"]: m for m in project.get("media", [])}


def main_length(project: dict) -> float:
    media = _media(project)
    return sum(clip_length(c, media[c["media"]]) for c in project.get("clips", [])
               if c.get("media") in media)


def music_end(project: dict) -> float:
    media = _media(project)
    ends = [float(m.get("start") or 0) + clip_length(m, media[m["media"]])
            for m in project.get("music", []) if m.get("media") in media and not m.get("off")]
    return max(ends, default=0.0)


def normalize(data: dict) -> dict:
    """Vérifie un projet lu sur disque et complète les champs manquants."""
    if not isinstance(data, dict) or not isinstance(data.get("media", []), list):
        raise ValueError("Ce fichier n'est pas un projet Clap.")
    p = empty()
    p["media"] = [m for m in data.get("media", []) if isinstance(m, dict) and m.get("id")
                  and m.get("path")]
    ids = {m["id"] for m in p["media"]}
    for key in ("clips", "music", "overlays"):
        p[key] = [c for c in data.get(key, []) if isinstance(c, dict) and c.get("media") in ids]
    p["texts"] = [t for t in data.get("texts", []) if isinstance(t, dict)]
    for k, v in data.items():  # réglages de l'interface (zoom…), gardés tels quels
        if k not in p:
            p[k] = v
    return p


def save(project: dict, path: str | Path) -> None:
    path = Path(path)
    tmp = path.with_name(path.name + ".tmp")
    tmp.write_text(json.dumps(project, ensure_ascii=False, indent=1), encoding="utf-8")
    tmp.replace(path)


def load(path: str | Path) -> dict:
    try:
        data = json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as e:
        raise ValueError("Impossible de lire ce projet.") from e
    return normalize(data)
