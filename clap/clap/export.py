"""Export du montage avec FFmpeg : construction de la commande et suivi de la progression.

Le projet (voir project.py) contient trois pistes :
- « clips » : la piste principale, vidéos et images mises bout à bout ;
- « music » : des sons (musique, voix off) posés à un instant donné, mixés par-dessus ;
- « texts » : des textes affichés par-dessus l'image entre deux instants.
"""

from __future__ import annotations

import os
import re
import tempfile
import threading
from pathlib import Path

from . import tools
from .project import clip_length, main_length, music_end

VIDEO_FORMATS = {"mp4", "mkv", "webm"}
AUDIO_FORMATS = {"mp3", "wav", "m4a", "flac"}
QUALITY = {  # preset x264, CRF x264, CRF VP9, débit audio
    "rapide": ("veryfast", 24, 36, "160k"),
    "normale": ("medium", 21, 32, "192k"),
    "haute": ("slow", 18, 28, "256k"),
}
SR = 48000


class ExportError(Exception):
    pass


def _f(x: float) -> str:
    return f"{max(0.0, x):.3f}"


def _esc_path(p: str) -> str:
    """Chemin de fichier pour une option de filtre FFmpeg (fontfile=, textfile=)."""
    p = str(p).replace("\\", "/").replace(":", "\\:").replace("'", "\\'")
    return f"'{p}'"


def default_font() -> str | None:
    cands = [os.environ["CLAP_FONT"]] if os.environ.get("CLAP_FONT") else []  # Android : police fournie
    if os.name == "nt":
        windir = os.environ.get("WINDIR", "C:/Windows")
        cands += [f"{windir}/Fonts/segoeuib.ttf", f"{windir}/Fonts/arialbd.ttf",
                  f"{windir}/Fonts/arial.ttf"]
    cands += ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", "/Library/Fonts/Arial.ttf"]
    return next((c for c in cands if Path(c).is_file()), None)


def output_size(project: dict, resolution) -> tuple[int, int]:
    """Taille de l'image exportée.

    Le format du montage est celui choisi (project["canvas"] : taille d'un élément ou format
    tout fait), sinon celui de la 1re vidéo. « resolution » (1080, 720…) fixe le petit côté :
    720 donne 1280×720 en paysage et 720×1280 en portrait.
    """
    w, h = canvas_size(project)
    if resolution not in (None, "", "source"):
        target = int(resolution)
        k = target / min(w, h)
        w, h = w * k, h * k
    # Pas plus grand que la 4K, et des dimensions paires (obligatoire en H.264).
    scale = min(1.0, 3840 / max(w, h))
    w, h = w * scale, h * scale
    return max(2, int(round(w / 2)) * 2), max(2, int(round(h / 2)) * 2)


def crop_box(c: dict, m: dict) -> tuple[int, int, int, int] | None:
    """Recadrage d'un élément en pixels exacts de la source (x, y, largeur, hauteur) ; None sans recadrage.

    c["crop"] = {"x", "y", "w", "h"} en fractions de l'image d'origine (0 à 1)."""
    cr = c.get("crop")
    W, H = float(m.get("width") or 0), float(m.get("height") or 0)
    if not isinstance(cr, dict) or W <= 0 or H <= 0:
        return None
    try:
        x, y = max(0.0, float(cr.get("x", 0))), max(0.0, float(cr.get("y", 0)))
        w, h = min(1.0 - x, float(cr.get("w", 1))), min(1.0 - y, float(cr.get("h", 1)))
    except (TypeError, ValueError):
        return None
    if w >= 0.999 and h >= 0.999:
        return None
    pw, ph = max(2, int(round(W * w))), max(2, int(round(H * h)))
    px, py = int(round(W * x)), int(round(H * y))
    return min(px, int(W) - pw), min(py, int(H) - ph), pw, ph


def crop_dims(c: dict, m: dict) -> tuple[float, float]:
    """Taille de l'élément une fois recadré (celle de la source sans recadrage)."""
    b = crop_box(c, m)
    return (float(b[2]), float(b[3])) if b else (float(m.get("width") or 0), float(m.get("height") or 0))


def crop_filter(c: dict, m: dict) -> str:
    """Filtre FFmpeg du recadrage (avec une virgule), vide sans recadrage."""
    b = crop_box(c, m)
    return f"crop={b[2]}:{b[3]}:{b[0]}:{b[1]}:exact=1," if b else ""  # exact : au pixel près, même impair


def canvas_size(project: dict) -> tuple[float, float]:
    cv = project.get("canvas") or {}
    try:
        if float(cv.get("w") or 0) > 0 and float(cv.get("h") or 0) > 0:
            return float(cv["w"]), float(cv["h"])
    except (TypeError, ValueError):
        pass
    media = {m["id"]: m for m in project.get("media", [])}
    for c in project.get("clips", []):
        m = media.get(c["media"])
        if m and m.get("width") and m.get("height"):
            return crop_dims(c, m)
    return 1920.0, 1080.0


def track_volume(project: dict, track: str) -> float:
    """Volume d'une piste entière : « video » (le son des vidéos) ou « music » (piste Son)."""
    t = (project.get("tracks") or {}).get(track) or {}
    if t.get("mute"):
        return 0.0
    try:
        return max(0.0, min(2.0, float(t.get("volume", 1.0))))
    except (TypeError, ValueError):
        return 1.0


def follow_geometry(m: dict, W: int, H: int):
    """Taille de l'image agrandie pour remplir le cadre (comme « Remplir »)."""
    sw, sh = float(m.get("width") or W), float(m.get("height") or H)
    k = max(W / sw, H / sh)
    SW, SH = max(W, int(round(sw * k / 2)) * 2), max(H, int(round(sh * k / 2)) * 2)
    return SW, SH


def follow_filter(i: int, c: dict, m: dict, W: int, H: int, length: float, speed: float, wd: Path) -> str:
    """« Suivre le visage » : l'image remplit le cadre et la fenêtre de recadrage suit le
    visage principal (trajet lissé), mise à jour 15 fois par seconde."""
    from .faces import follow_at
    SW, SH = follow_geometry(m, W, H)
    path, t_in = c.get("follow") or [], float(c.get("in") or 0)
    still = m.get("kind") == "image" or bool(c.get("freeze"))

    def pos(t_out):
        ts = t_in if still else t_in + t_out * speed
        cx, cy = follow_at(path, ts)
        return (int(min(max(0, cx * SW - W / 2), SW - W)), int(min(max(0, cy * SH - H / 2), SH - H)))
    x0, y0 = pos(0)
    cmds = []
    for k in range(int(length / BLUR_STEP) + 2):
        t = k * BLUR_STEP
        x, y = pos(t)
        cmds.append(f"{t:.3f} crop@f{i} x {x}, crop@f{i} y {y};")
    f = wd / f"cadre{i}.txt"
    f.write_text("\n".join(cmds) + "\n", encoding="utf-8")
    return (f"sendcmd=f={_esc_path(str(f))},scale={SW}:{SH}:eval=frame,setsar=1,"
            f"crop@f{i}=w={W}:h={H}:x={x0}:y={y0}")


def fit_filter(fit: str | None, W: int, H: int) -> str:
    """Mise à la taille du montage : entière (bandes noires), remplir (recadrer) ou étirer."""
    if fit in ("remplir", "suivre"):
        return (f"scale={W}:{H}:force_original_aspect_ratio=increase:eval=frame,"
                f"crop={W}:{H},setsar=1")
    if fit == "etirer":
        return f"scale={W}:{H}:eval=frame,setsar=1"
    return (f"scale={W}:{H}:force_original_aspect_ratio=decrease:eval=frame,"
            f"pad={W}:{H}:(ow-iw)/2:(oh-ih)/2:color=black,setsar=1")


def output_fps(project: dict) -> float:
    media = {m["id"]: m for m in project.get("media", [])}
    for c in project.get("clips", []):
        m = media.get(c["media"])
        if m and m.get("kind") == "video" and m.get("fps"):
            return min(60.0, max(10.0, round(float(m["fps"]), 3)))
    return 30.0


def _atempo(speed: float) -> str:
    parts = []
    s = speed
    while s > 2.0:
        parts.append("atempo=2.0")
        s /= 2.0
    while s < 0.5:
        parts.append("atempo=0.5")
        s /= 0.5
    if abs(s - 1.0) > 1e-6:
        parts.append(f"atempo={s:.4f}")
    return ",".join(parts)


def total_duration(project: dict, kind: str) -> float:
    main = main_length(project)
    if kind == "video":
        return main
    return max(main, music_end(project))


def build_command(project: dict, out_path: str, kind: str = "video", fmt: str = "mp4",
                  resolution="source", quality: str = "normale", workdir: str | None = None,
                  extra_out: list[str] | None = None) -> tuple[list[str], float]:
    """Renvoie (arguments ffmpeg, durée totale en secondes)."""
    if kind not in ("video", "audio"):
        raise ExportError("Type d'export inconnu.")
    if kind == "video" and fmt not in VIDEO_FORMATS:
        raise ExportError("Format vidéo inconnu.")
    if kind == "audio" and fmt not in AUDIO_FORMATS:
        raise ExportError("Format audio inconnu.")
    media = {m["id"]: m for m in project.get("media", [])}
    clips = [c for c in project.get("clips", []) if c.get("media") in media]
    music = [m for m in project.get("music", []) if m.get("media") in media and not m.get("off")
             and media[m["media"]].get("has_audio")]
    overlays = [o for o in project.get("overlays", []) if o.get("media") in media and not o.get("off")
                and media[o["media"]].get("has_video")]
    # Le son des vidéos superposées est mixé comme celui de la piste Son.
    music = music + [{**o, "voice": None} for o in overlays if media[o["media"]].get("has_audio")
                     and media[o["media"]]["kind"] == "video" and not o.get("mute")]
    total = total_duration(project, kind)
    if kind == "video" and not clips:
        raise ExportError("Ajoute au moins une vidéo ou une image dans la piste principale.")
    if total <= 0:
        raise ExportError("Le montage est vide.")

    preset, crf, vp9_crf, abr = QUALITY.get(quality, QUALITY["normale"])
    W, H = output_size(project, resolution)
    fps = output_fps(project)
    want_video = kind == "video"
    wd = Path(workdir or tempfile.mkdtemp(prefix="clap-"))
    wd.mkdir(parents=True, exist_ok=True)
    args = [tools.ffmpeg() or "ffmpeg", "-hide_banner", "-y", "-nostdin"]
    graph: list[str] = []
    n_in = 0
    pairs: list[str] = []

    for i, c in enumerate(clips):
        m = media[c["media"]]
        length = clip_length(c, m)
        freeze = bool(c.get("freeze")) and m["kind"] == "video"
        speed = float(c.get("speed") or 1.0) if m["kind"] == "video" and not freeze else 1.0
        fin = min(float(c.get("fade_in") or 0), length / 2)
        fout = min(float(c.get("fade_out") or 0), length / 2)
        if m["kind"] == "image":
            if want_video:
                args += ["-loop", "1", "-framerate", f"{fps:g}", "-t", _f(length), "-i", m["path"]]
        elif freeze:  # une seule image, tenue « hold » secondes
            args += ["-ss", _f(float(c.get("in") or 0)), "-t", "1", "-i", m["path"]]
        else:
            src_in = float(c.get("in") or 0)
            args += ["-ss", _f(src_in), "-t", _f(length * speed), "-i", m["path"]]
        idx = None
        if m["kind"] == "video" or want_video:
            idx = n_in
            n_in += 1
        if want_video:
            src = f"[{idx}:v:0]"
            blur = blur_chain(i, c, m, src, length * speed, wd)
            if blur:
                graph.extend(blur[0])
                src = blur[1]
            if freeze:
                src = f"{src}trim=end_frame=1,tpad=stop_mode=clone:stop_duration={_f(length + 1)},"
            fit = fit_filter(c.get("fit"), W, H)
            if c.get("fit") == "suivre" and c.get("follow") and not crop_box(c, m):
                fit = follow_filter(i, c, m, W, H, length, speed, wd)
            v = (f"{src}setpts=(PTS-STARTPTS)/{speed:.4f},"
                 f"{crop_filter(c, m)}{fit},fps={fps:g},"
                 f"{fx_filter(c.get('fx'), W, H, fps, length)}"
                 f"format=yuv420p,trim=duration={_f(length)}")
            if fin > 0:
                v += f",fade=t=in:st=0:d={_f(fin)}"
            if fout > 0:
                v += f",fade=t=out:st={_f(length - fout)}:d={_f(fout)}"
            graph.append(v + f"[v{i}]")
        vol = 0.0 if c.get("mute") else float(c.get("volume", 1.0)) * track_volume(project, "video")
        if m["kind"] == "video" and m.get("has_audio") and vol > 0 and not freeze:
            a = f"[{idx}:a:0]asetpts=PTS-STARTPTS,aresample={SR},aformat=sample_fmts=fltp:channel_layouts=stereo"
            if voice_filter(c.get("voice")):
                a += "," + voice_filter(c.get("voice"))
            tempo = _atempo(speed)
            if tempo:
                a += "," + tempo
            a += f",volume={vol:.3f}"
            if fin > 0:
                a += f",afade=t=in:st=0:d={_f(fin)}"
            if fout > 0:
                a += f",afade=t=out:st={_f(length - fout)}:d={_f(fout)}"
            a += f",apad,atrim=duration={_f(length)}"
        else:
            a = f"anullsrc=r={SR}:cl=stereo,atrim=duration={_f(length)},aformat=sample_fmts=fltp"
        graph.append(a + f"[a{i}]")
        pairs.append(f"[v{i}][a{i}]" if want_video else f"[a{i}]")

    if clips:
        graph.append("".join(pairs) + f"concat=n={len(clips)}:v={1 if want_video else 0}:a=1"
                     + ("[vcat][acat]" if want_video else "[acat]"))
        graph.append(f"[acat]apad,atrim=duration={_f(total)}[abase]")
    else:
        graph.append(f"anullsrc=r={SR}:cl=stereo,atrim=duration={_f(total)},"
                     "aformat=sample_fmts=fltp[abase]")

    mix = ["[abase]"]
    for j, mu in enumerate(music):
        m = media[mu["media"]]
        start = max(0.0, float(mu.get("start") or 0))
        if start >= total:
            continue
        length = min(clip_length(mu, m), total - start)
        if length <= 0:
            continue
        args += ["-ss", _f(float(mu.get("in") or 0)), "-t", _f(length), "-i", m["path"]]
        idx = n_in
        n_in += 1
        vol = 0.0 if mu.get("mute") else float(mu.get("volume", 1.0)) * track_volume(project, "music")
        a = (f"[{idx}:a:0]asetpts=PTS-STARTPTS,aresample={SR},"
             f"aformat=sample_fmts=fltp:channel_layouts=stereo,volume={vol:.3f}")
        if voice_filter(mu.get("voice")):
            a += "," + voice_filter(mu.get("voice"))
        fin = min(float(mu.get("fade_in") or 0), length / 2)
        fout = min(float(mu.get("fade_out") or 0), length / 2)
        if fin > 0:
            a += f",afade=t=in:st=0:d={_f(fin)}"
        if fout > 0:
            a += f",afade=t=out:st={_f(length - fout)}:d={_f(fout)}"
        ms = int(round(start * 1000))
        if ms:
            a += f",adelay={ms}|{ms}"
        graph.append(a + f"[m{j}]")
        mix.append(f"[m{j}]")
    if len(mix) > 1:
        graph.append("".join(mix) + f"amix=inputs={len(mix)}:duration=first:dropout_transition=0:"
                     "normalize=0,alimiter=limit=0.97:level=false[aout]")
    else:
        graph.append("[abase]anull[aout]")
    cam = cam_settings(project)
    aout = "[aout]"
    if cam and cam["son"]:
        # Source dans le graphe (pas « -f lavfi » : absent du FFmpeg d'Android).
        graph.append(f"anoisesrc=r={SR}:c=pink:a=0.012:d={_f(total + 1)},"
                     f"aformat=sample_fmts=fltp:channel_layouts=stereo,highpass=f=300,lowpass=f=6000,"
                     f"volume={0.15 + 0.25 * cam['usure']:.2f}[camhiss]")
        graph.append(f"[aout]{cam_audio_filter()}[acamf]")
        graph.append("[acamf][camhiss]amix=inputs=2:duration=first:normalize=0[acam]")
        aout = "[acam]"

    vout = "[vcat]"
    if want_video:
        # Superpositions : chaque élément (fond retiré ou non) est posé par-dessus, dans l'ordre.
        for j, o in enumerate(overlays):
            m = media[o["media"]]
            start = max(0.0, float(o.get("start") or 0))
            length = min(clip_length(o, m), total - start)
            if start >= total or length <= 0:
                continue
            src_in = float(o.get("in") or 0)
            if m["kind"] == "image":
                args += ["-loop", "1", "-framerate", f"{fps:g}", "-t", _f(length), "-i", m["path"]]
            else:
                args += ["-ss", _f(src_in), "-t", _f(length), "-i", m["path"]]
            idx = n_in
            n_in += 1
            sw, sh = crop_dims(o, m)
            sw, sh = sw or float(W), sh or float(H)
            ow = max(2, int(round(float(o.get("scale", 0.4)) * W / 2)) * 2)
            oh = max(2, int(round(ow * sh / sw / 2)) * 2)
            ox = int(round(float(o.get("x", 0.5)) * W - ow / 2))
            oy = int(round(float(o.get("y", 0.5)) * H - oh / 2))
            chain = (f"[{idx}:v:0]setpts=PTS-STARTPTS,fps={fps:g},{crop_filter(o, m)}scale={ow}:{oh},setsar=1,format=rgba,"
                     f"trim=duration={_f(length)}")
            bg = o.get("bg") or {}
            if bg.get("mode") == "couleur":
                from .detour import colorkey_filter
                chain += "," + colorkey_filter(bg)
            graph.append(chain + f"[os{j}]")
            cur = f"[os{j}]"
            if bg.get("mode") == "ia":
                from .detour import mask_path
                mk = mask_path(m)
                if not mk.exists():
                    raise ExportError(f"Le détourage de « {m['name']} » n'est pas encore prêt.")
                if m["kind"] == "image":
                    args += ["-loop", "1", "-framerate", f"{fps:g}", "-t", _f(length), "-i", str(mk)]
                else:
                    args += ["-ss", _f(src_in), "-t", _f(length), "-i", str(mk)]
                midx = n_in
                n_in += 1
                graph.append(f"[{midx}:v:0]setpts=PTS-STARTPTS,fps={fps:g},scale={int(m.get('width') or W)}:{int(m.get('height') or H)},"
                             f"{crop_filter(o, m)}scale={ow}:{oh},format=gray,"
                             f"trim=duration={_f(length)}[om{j}]")
                graph.append(f"{cur}[om{j}]alphamerge[oa{j}]")
                cur = f"[oa{j}]"
            post = []
            op = max(0.0, min(1.0, float(o.get("opacity", 1.0))))
            if op < 0.999:
                post.append(f"colorchannelmixer=aa={op:.3f}")
            fin = min(float(o.get("fade_in") or 0), length / 2)
            fout = min(float(o.get("fade_out") or 0), length / 2)
            if fin > 0:
                post.append(f"fade=t=in:st=0:d={_f(fin)}:alpha=1")
            if fout > 0:
                post.append(f"fade=t=out:st={_f(length - fout)}:d={_f(fout)}:alpha=1")
            post.append(f"setpts=PTS+{start:.3f}/TB")
            graph.append(f"{cur}{','.join(post)}[ov{j}]")
            graph.append(f"{vout}[ov{j}]overlay=x={ox}:y={oy}:eof_action=pass:format=auto"
                         f":enable='between(t,{start:.3f},{start + length:.3f})'[vo{j}]")
            vout = f"[vo{j}]"
        # Effet caméscope : sur toute l'image (superpositions comprises), sous les textes.
        if cam:
            graph.append(f"{vout}{cam_image_filter(cam, W, H)}[camv]")
            _, g, vout = cam_overlay(cam, "[camv]", W, H, default_font(), wd, n_in, fps, total)
            graph.extend(g)
        # « off » : texte lié à un moment de vidéo qui a été coupé du montage.
        texts = [t for t in project.get("texts", []) if str(t.get("text", "")).strip() and not t.get("off")]
        font = default_font()
        if texts and font:
            chain = []
            for k, t in enumerate(texts):
                if t.get("kind") == "bandeau":
                    chain.extend(bandeau_filters(t, k, W, H, font, wd))
                    continue
                animated = word_filters(t, k, W, H, font, wd)
                if animated:  # sous-titre animé : le mot prononcé s'allume
                    chain.extend(animated)
                    continue
                tf = wd / f"texte{k}.txt"
                s, e = float(t.get("start") or 0), float(t.get("end") or 0)
                size = max(8, int(round(H * float(t.get("size") or 8) / 100)))
                boxed = t.get("box", True) is not False
                text, size = fit_text(str(t["text"]), size, W, H, font, boxed)
                tf.write_text(text, encoding="utf-8", newline="\n")  # pas de \r\n : drawtext y verrait 2 retours
                pad = text_pad(size, boxed)
                color = _color(t.get("color"))
                x, y = float(t.get("x", 0.5)), float(t.get("y", 0.85))
                # La position garde le texte (et son fond) entièrement dans l'image.
                dt = (f"drawtext=fontfile={_esc_path(font)}:textfile={_esc_path(str(tf))}:expansion=none"
                      f":fontsize={size}:fontcolor={color}:line_spacing={line_gap(font, size, 1.2)}"
                      f":x={pad}+(w-text_w-{2 * pad})*{x:.4f}:y={pad}+(h-text_h-{2 * pad})*{y:.4f}"
                      f":enable='between(t,{s:.3f},{e:.3f})'")
                if ffmpeg_major() >= 6:
                    dt += ":text_align=C"  # lignes centrées entre elles, comme dans l'aperçu
                if boxed:
                    dt += f":box=1:boxcolor=black@0.45:boxborderw={pad}"
                else:
                    dt += f":borderw={max(1, size // 18)}:bordercolor=black@0.8"
                chain.append(dt)
            graph.append(vout + ",".join(chain) + "[vtxt]")
            vout = "[vtxt]"

    fc = ";".join(graph)
    if len(fc) > 6000:
        # Graphe trop long pour une ligne de commande Windows (beaucoup de sous-titres) :
        # FFmpeg le lit dans un fichier.
        script = wd / "filtres.txt"
        script.write_text(fc, encoding="utf-8")
        opt = "-/filter_complex" if ffmpeg_major() >= 7 else "-filter_complex_script"
        args += [opt, str(script)]
    else:
        args += ["-filter_complex", fc]
    if want_video:
        args += ["-map", vout, "-map", aout, "-t", _f(total), "-r", f"{fps:g}"]
        if fmt == "webm":
            args += ["-c:v", "libvpx-vp9", "-crf", str(vp9_crf), "-b:v", "0", "-row-mt", "1",
                     "-deadline", "good", "-cpu-used", "4" if quality != "haute" else "2",
                     "-c:a", "libopus", "-b:a", abr]
        else:
            args += ["-c:v", "libx264", "-preset", preset, "-crf", str(crf), "-pix_fmt", "yuv420p",
                     "-c:a", "aac", "-b:a", abr]
            if fmt == "mp4":
                args += ["-movflags", "+faststart"]
    else:
        args += ["-map", aout, "-t", _f(total), "-vn"]
        if fmt == "mp3":
            args += ["-c:a", "libmp3lame", "-b:a", "320k" if quality == "haute" else abr]
        elif fmt == "wav":
            args += ["-c:a", "pcm_s16le"]
        elif fmt == "flac":
            args += ["-c:a", "flac"]
        else:
            args += ["-c:a", "aac", "-b:a", abr]
    args += list(extra_out or [])
    args += ["-progress", "pipe:1", "-nostats", "-loglevel", "error", str(out_path)]
    return args, total


# Effets d'image du mode fun : (couleurs, zoom lent sur toute la durée, après le zoom).
FX = {
    "sordide": ("eq=saturation=0.12:contrast=1.25:brightness=-0.06,vignette=angle=PI/3.5", 0.12, ""),
    "docu": ("eq=saturation=1.18:gamma_r=1.04:gamma_b=0.94", 0.08, ""),
    "trailer": ("eq=contrast=1.22:saturation=0.8:brightness=-0.03,"
                "colorbalance=rs=-0.06:bs=0.08:rh=0.08:bh=-0.06", 0.10,
                # bandes noires du cinémascope (2,39:1), fixes pendant le zoom
                "drawbox=x=0:y=0:w=iw:h=ih*0.12:color=black:t=fill,"
                "drawbox=x=0:y=ih*0.88:w=iw:h=ih*0.12:color=black:t=fill"),
    "pub": ("eq=saturation=1.55:contrast=1.1:brightness=0.04", 0.06, ""),
    "scratch": ("eq=saturation=0.8:contrast=1.08", 0.05, ""),  # arrêt sur image du mème
    "asuivre": ("colorchannelmixer=.393:.769:.189:0:.349:.686:.168:0:.272:.534:.131,"
                "vignette=angle=PI/4", 0.0, ""),
}


def fx_filter(fx, W: int, H: int, fps: float, length: float) -> str:
    """Effet d'image du mode fun (couleurs, zoom lent, habillage). Vide sans effet."""
    if fx not in FX:
        return ""
    color, zoom, after = FX[fx]
    out = color + ","
    if zoom:
        frames = max(1, int(length * fps))
        out += (f"zoompan=z='1+{zoom}*on/{frames}':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)'"
                f":d=1:s={W}x{H}:fps={fps:g},")
    if after:
        out += after + ","
    return out


# --- Effet caméscope (tout le montage) ---------------------------------------------------------
MOIS = ["JANV", "FÉVR", "MARS", "AVR", "MAI", "JUIN", "JUIL", "AOÛT", "SEPT", "OCT", "NOV", "DÉC"]


def cam_settings(project: dict) -> dict | None:
    """Réglages de l'effet caméscope, complétés par défaut ; None s'il est éteint."""
    cam = project.get("cam")
    if not isinstance(cam, dict) or not cam.get("on"):
        return None
    out = {"usure": 0.5, "rec": True, "date": True, "jour": "", "heure": "", "son": True}
    out.update({k: v for k, v in cam.items() if v is not None})
    out["usure"] = max(0.0, min(1.0, float(out["usure"])))
    return out


def cam_date_text(jour: str) -> str:
    """« 2026-12-26 » → « 26 DÉC 2026 » (date du jour si vide ou illisible)."""
    import datetime as _dt
    try:
        d = _dt.date.fromisoformat(str(jour))
    except ValueError:
        d = _dt.date.today()
    return f"{d.day} {MOIS[d.month - 1]} {d.year}"


def cam_start_seconds(heure: str) -> int:
    """« 14:32 » → secondes depuis minuit (heure actuelle si vide ou illisible)."""
    import datetime as _dt
    try:
        h, m = (int(x) for x in str(heure).split(":")[:2])
        return (h % 24) * 3600 + (m % 60) * 60
    except ValueError:
        n = _dt.datetime.now()
        return n.hour * 3600 + n.minute * 60


def cam_image_filter(cam: dict, W: int, H: int) -> str:
    """Image de cassette vidéo : moins nette, couleurs qui bavent, grain, lignes, vignette."""
    s = cam["usure"]
    small = max(160, int(W * (0.72 - 0.37 * s)) // 2 * 2)  # définition d'une cassette VHS
    shift = max(1, round(W / 640 * (1.5 + 3 * s)))  # couleurs décalées vers la droite
    line = max(2, round(H / 180))
    return (f"scale={small}:-2:flags=bilinear,scale={W}:{H}:flags=bicubic,setsar=1,"
            f"chromashift=cbh={shift}:crh=-{shift}:edge=smear,"
            f"eq=saturation={1.18 + 0.15 * s:.2f}:contrast=1.06:brightness=0.015:gamma_b=0.94,"
            f"colorbalance=rs=0.03:bs=-0.02:rh=0.02,"
            f"noise=c0s={round(5 + 13 * s)}:c0f=t:c1s={round(3 + 8 * s)}:c1f=t,"
            f"drawgrid=w=iw:h={line}:t=1:c=black@{0.06 + 0.10 * s:.2f},"
            f"vignette=angle=PI/5")


def cam_overlay(cam: dict, vin: str, W: int, H: int, font: str | None, wd: Path, n_in: int,
                fps: float, total: float) -> tuple[list[str], list[str], str]:
    """Habillage du caméscope : « ● REC » qui clignote, batterie, heure qui tourne et date.

    Renvoie (entrées FFmpeg en plus, morceaux du graphe, sortie)."""
    args: list[str] = []
    graph: list[str] = []
    m = round(H * 0.055)  # marge
    size = max(10, round(H * 0.055))
    sh = max(1, size // 14)
    out = vin
    if cam["rec"]:
        # Point rouge rond, dessiné (pas de police nécessaire), clignotant une seconde sur deux.
        d = max(8, round(size * 0.8)) // 2 * 2
        r = d / 2
        graph.append(f"color=c=black@0:s={d}x{d}:r={fps:g}:d={_f(total + 1)},format=rgba,geq=r=235:g=30:b=30:a='if(lte(hypot(X-{r - 0.5:.1f},Y-{r - 0.5:.1f}),{r - 0.6:.1f}),255,0)'[camdot]")
        graph.append(f"{out}[camdot]overlay=x={m}:y={m + round((size - d) / 2)}:shortest=0:eof_action=pass"
                     f":enable='lt(mod(t,1),0.6)'[camr]")
        out = "[camr]"
        # Batterie en haut à droite : contour, borne et trois barres.
        bw, bh = round(size * 1.5), round(size * 0.8)
        bx, by = W - m - bw, m + round((size - bh) / 2)
        t = max(2, round(bh / 9))
        bars = []
        for k in range(3):
            gap = t * 2
            cw = (bw - 2 * gap - 2 * t) // 3
            bars.append(f"drawbox=x={bx + gap + k * (cw + t)}:y={by + gap}:w={cw}:h={bh - 2 * gap}:color=white@0.95:t=fill")
        graph.append(f"{out}drawbox=x={bx}:y={by}:w={bw}:h={bh}:color=white@0.95:t={t},"
                     f"drawbox=x={bx + bw}:y={by + bh // 4}:w={t * 2}:h={bh // 2}:color=white@0.95:t=fill,"
                     + ",".join(bars) + "[camb]")
        out = "[camb]"
    if font:
        chain = []
        common = (f"fontfile={_esc_path(font)}:fontsize={size}:fontcolor=white"
                  f":shadowcolor=black@0.7:shadowx={sh}:shadowy={sh}")
        if cam["rec"]:
            tf = wd / "cam_rec.txt"
            tf.write_text("REC", encoding="utf-8")
            chain.append(f"drawtext={common}:textfile={_esc_path(str(tf))}:expansion=none"
                         f":x={m + round(size * 1.1)}:y={m}")
        if cam["date"]:
            tf = wd / "cam_date.txt"
            tf.write_text(cam_date_text(cam["jour"]), encoding="utf-8")
            chain.append(f"drawtext={common}:textfile={_esc_path(str(tf))}:expansion=none"
                         f":x=w-tw-{m}:y=h-th-{m}")
            tf = wd / "cam_heure.txt"  # l'heure avance pendant la vidéo
            tf.write_text(f"%{{pts:gmtime:{cam_start_seconds(cam['heure'])}:%H\\:%M\\:%S}}", encoding="utf-8")
            chain.append(f"drawtext={common}:textfile={_esc_path(str(tf))}"
                         f":x=w-tw-{m}:y=h-{m + round(size * 2.2)}")
        if chain:
            graph.append(out + ",".join(chain) + "[camt]")
            out = "[camt]"
    return args, graph, out


def cam_audio_filter() -> str:
    """Son de caméscope : micro intégré (graves et aigus coupés) et léger souffle de bande."""
    return "highpass=f=140,lowpass=f=7000,acompressor=threshold=0.2:ratio=3:attack=10:release=200"


# --- Anonymisation : voix robot et flou des visages ---------------------------------------------
VOICES = {  # nom : (hauteur de la voix, libellé)
    "grave": (0.78, "Grave"),
    "tresgrave": (0.66, "Très grave"),
    "aigu": (1.32, "Aiguë"),
    "robot": (0.9, "Robot"),  # anciens projets : voix « robotisée », peu compréhensible
}


def voice_filter(voice) -> str:
    """Voix déguisée comme dans les reportages : hauteur changée (plus grave ou plus aiguë)
    sans changer le débit. Le timbre bouge avec la hauteur, ce qui rend la personne
    méconnaissable tout en restant parfaitement compréhensible."""
    if voice not in VOICES:
        return ""
    k = VOICES[voice][0]
    pitch = f"asetrate={SR}*{k},aresample={SR},{_atempo(1 / k)}"
    if voice == "robot":
        robot = ("afftfilt=real='hypot(re,im)*sin(0)':imag='hypot(re,im)*cos(0)'"
                 ":win_size=512:overlap=0.75")
        return f"{pitch},{robot},volume=1.5,alimiter=limit=0.95:level=false"
    # Un peu de compression : la voix reste nette et au même niveau qu'avant.
    return (f"{pitch},highpass=f=70,acompressor=threshold=-20dB:ratio=2.5:attack=8:release=120:makeup=1.5,"
            "alimiter=limit=0.95:level=false")


BLUR_STEP = 1 / 15   # le flou suit le visage 15 fois par seconde
OVAL_FEATHER = 6     # bord adouci de l'ovale : le dernier sixième du rayon


def blur_boxes(tracks: list, margin: float, sw: int, sh: int, t0: float, dur: float, still: bool):
    """Pour chaque visage : taille fixe de la zone floue (en pixels) et positions dans le temps.

    Renvoie [(largeur, hauteur, [(t, x, y) ou (t, None, None) si absent, …]), …].
    """
    from .faces import box_at
    out = []
    for tr in tracks:
        samples = tr.get("samples") or []
        if not samples:
            continue
        cw = min(sw, max(8, max(s[3] for s in samples) * sw * (1 + 2 * margin)))
        # Le détecteur encadre le visage sans le haut du front : un peu plus haut que large.
        ch = min(sh, max(8, max(s[4] for s in samples) * sh * (1.2 + 2 * margin)))
        cw, ch = int(cw) // 2 * 2, int(ch) // 2 * 2
        pos = []
        steps = 1 if still else int(dur / BLUR_STEP) + 2
        for k in range(steps):
            t = k * BLUR_STEP
            # Photo ou image figée : la position du visage à l'instant affiché, fixe.
            b = (box_at(samples, t0) or samples[0][1:5]) if still else box_at(samples, t0 + t)
            if b is None:
                pos.append((t, None, None))
                continue
            cx, cy = (b[0] + b[2] / 2) * sw, (b[1] + b[3] * 0.4) * sh
            x = int(min(max(0, cx - cw / 2), sw - cw))
            y = int(min(max(0, cy - ch / 2), sh - ch))
            pos.append((t, x, y))
        out.append((cw, ch, pos))
    return out


def blur_chain(i: int, c: dict, m: dict, src: str, dur: float, wd: Path):
    """Filtres qui floutent les visages choisis d'un élément ; None s'il n'y en a pas."""
    bl = c.get("blur") or {}
    tracks = bl.get("tracks") or []
    sw, sh = int(m.get("width") or 0), int(m.get("height") or 0)
    if not tracks or not sw or not sh:
        return None
    oval = bl.get("shape", "ovale") != "rectangle"
    boxes = blur_boxes(tracks, float(bl.get("margin", 0.35)) + (0.1 if oval else 0), sw, sh,
                       float(c.get("in") or 0), dur, m.get("kind") == "image" or bool(c.get("freeze")))
    if not boxes:
        return None
    lines, cmds = [], []
    n = len(boxes)
    first = []
    for k, (cw, ch, pos) in enumerate(boxes):
        p0 = next(((x, y) for _, x, y in pos if x is not None), (0, 0))
        first.append(p0)
        for t, x, y in pos:
            if x is None:  # visage absent : la zone floue sort de l'image
                cmds.append(f"{t:.3f} overlay@o{i}_{k} x {-4 * sw}, overlay@o{i}_{k} y {-4 * sh};")
            else:
                cmds.append(f"{t:.3f} crop@b{i}_{k} x {x}, crop@b{i}_{k} y {y}, "
                            f"overlay@o{i}_{k} x {x}, overlay@o{i}_{k} y {y};")
    f = wd / f"visages{i}.txt"
    f.write_text("\n".join(cmds) + "\n", encoding="utf-8")
    labels = "".join(f"[bs{i}_{k}]" for k in range(n + 1))
    lines.append(f"{src}setpts=PTS-STARTPTS,sendcmd=f={_esc_path(str(f))},split={n + 1}{labels}")
    strength = {"leger": 8, "fort": 4}.get(bl.get("strength"), 4)  # fraction de la zone
    cur = f"[bs{i}_0]"
    for k, (cw, ch, pos) in enumerate(boxes):
        x0, y0 = first[k]
        blur = (f"boxblur=luma_radius='min(w,h)/{strength * 2}':luma_power=4:"
                f"chroma_radius='min(cw,ch)/{strength * 2}':chroma_power=4")
        crop = f"[bs{i}_{k + 1}]crop@b{i}_{k}=w={cw}:h={ch}:x={x0}:y={y0}"
        if bl.get("shape", "ovale") == "rectangle":
            lines.append(f"{crop},{blur}[bq{i}_{k}]")
        else:
            # Ovale qui épouse le visage, aux bords adoucis : le flou est rendu transparent
            # hors de l'ellipse (masque calculé sur la zone découpée).
            # Format couleur fixé avant de séparer : sinon le masque (gris) déteindrait sur
            # toute l'image.
            lines.append(f"{crop},format=yuv420p,split[bc{i}_{k}][bm{i}_{k}]")
            lines.append(f"[bm{i}_{k}]geq=lum='255*clip((1-hypot((X-W/2)/(W/2),(Y-H/2)/(H/2)))*{OVAL_FEATHER},0,1)'"
                         f":cb=128:cr=128[bk{i}_{k}]")
            lines.append(f"[bc{i}_{k}]{blur},format=yuva420p[bf{i}_{k}]")
            lines.append(f"[bf{i}_{k}][bk{i}_{k}]alphamerge[bq{i}_{k}]")
        nxt = f"[bo{i}_{k}]"
        lines.append(f"{cur}[bq{i}_{k}]overlay@o{i}_{k}=x={x0}:y={y0}:eval=frame{nxt}")
        cur = nxt
    return lines, cur


_FF_MAJOR: dict[str, int] = {}


def ffmpeg_major() -> int:
    exe = tools.ffmpeg() or "ffmpeg"
    if exe not in _FF_MAJOR:
        major = 0
        try:
            out = tools.run([exe, "-version"], timeout=20).stdout.decode("utf-8", "replace")
            m = re.search(r"ffmpeg version n?(\d+)\.", out)
            major = int(m.group(1)) if m else 99  # version de développement (git-…) : récente
        except (OSError, ValueError):
            pass
        _FF_MAJOR[exe] = major
    return _FF_MAJOR[exe]


# --- Bandeau façon journal télévisé ------------------------------------------------------------
JT_RED = "0xd7141a"
# Styles de bandeau : barre, texte, filet, étiquette (fond, texte).
BANDEAUX = {
    "jt": ("white@0.96", "0x111111", JT_RED, JT_RED, "white"),
    "docu": ("black@0.55", "white", "0x8cc63f", "0x5e8d2b", "white"),
    "pub": ("0xffd400@1", "0x111111", "0xe4002b", "0xe4002b", "white"),
    "asuivre": ("0x3b2a14@0.88", "0xf3e3c3", "0xf3e3c3", "0x3b2a14", "0xf3e3c3"),
}


def bandeau_layout(title: str, kicker: str, W: int, H: int, font_path: str | None = None, width=None) -> dict:
    """Mise en page du bandeau (en pixels), partagée par les tests ; l'aperçu fait la même chose.

    En bas à gauche : une étiquette rouge (« FAIT DIVERS ») posée sur une barre blanche qui
    porte le titre en noir, avec un filet rouge à gauche.
    """
    width = width or _measure(font_path)
    s = min(H / 720, W / 1280 * 1.4)  # échelle : 1 en 720p (et pas trop grand en portrait)
    t_size = max(10, int(round(34 * s)))
    k_size = max(8, int(round(22 * s)))
    pad_x, pad_y = int(round(22 * s)), int(round(12 * s))
    k_pad_x, k_pad_y = int(round(14 * s)), int(round(7 * s))
    stripe = max(3, int(round(8 * s)))
    left = int(round(W * 0.05))
    max_text_w = W * 0.9 - stripe - 2 * pad_x
    text, t_size = fit_text(title.upper(), t_size, int(max_text_w / TEXT_MAX_W) + 1, H, font_path, boxed=False,
                            width=width)
    lines = text.split("\n")
    text_w = max(width(line, t_size) for line in lines)
    t_h = int(round(len(lines) * t_size * 1.18 + 2 * pad_y))
    t_w = int(round(stripe + 2 * pad_x + text_w))
    t_top = int(round(H * 0.9)) - t_h
    k_text = kicker.upper().strip()
    k_w = int(round(width(k_text, k_size) + 2 * k_pad_x)) if k_text else 0
    k_h = int(round(k_size * 1.2 + 2 * k_pad_y)) if k_text else 0
    return {"left": left, "title": text, "t_size": t_size, "t_top": t_top, "t_w": t_w, "t_h": t_h,
            "stripe": stripe, "pad_x": pad_x, "pad_y": pad_y, "kicker": k_text, "k_size": k_size,
            "k_w": k_w, "k_h": k_h, "k_top": t_top - k_h, "k_pad_x": k_pad_x, "k_pad_y": k_pad_y}


def bandeau_filters(t: dict, k: int, W: int, H: int, font: str, wd: Path) -> list[str]:
    L = bandeau_layout(str(t.get("text", "")), str(t.get("kicker", "")), W, H, font)
    s, e = float(t.get("start") or 0), float(t.get("end") or 0)
    on = f":enable='between(t,{s:.3f},{e:.3f})'"
    bar, ink, stripe, k_bg, k_ink = BANDEAUX.get(t.get("style") or "jt", BANDEAUX["jt"])
    f = [f"drawbox=x={L['left']}:y={L['t_top']}:w={L['t_w']}:h={L['t_h']}:color={bar}:t=fill{on}",
         f"drawbox=x={L['left']}:y={L['t_top']}:w={L['stripe']}:h={L['t_h']}:color={stripe}@1:t=fill{on}"]
    tf = wd / f"bandeau{k}.txt"
    tf.write_text(L["title"], encoding="utf-8", newline="\n")
    align = ":text_align=L" if ffmpeg_major() >= 6 else ""
    f.append(f"drawtext=fontfile={_esc_path(font)}:textfile={_esc_path(str(tf))}:expansion=none"
             f":fontsize={L['t_size']}:fontcolor={ink}:line_spacing={line_gap(font, L['t_size'], 1.18)}{align}"
             f":x={L['left'] + L['stripe'] + L['pad_x']}:y={L['t_top'] + L['pad_y']}{on}")
    if L["kicker"]:
        kf = wd / f"etiquette{k}.txt"
        kf.write_text(L["kicker"], encoding="utf-8", newline="\n")
        f.append(f"drawbox=x={L['left']}:y={L['k_top']}:w={L['k_w']}:h={L['k_h']}:color={k_bg}@1:t=fill{on}")
        f.append(f"drawtext=fontfile={_esc_path(font)}:textfile={_esc_path(str(kf))}:expansion=none"
                 f":fontsize={L['k_size']}:fontcolor={k_ink}"
                 f":x={L['left'] + L['k_pad_x']}:y={L['k_top'] + L['k_pad_y']}{on}")
    return f


def word_layout(t: dict, W: int, H: int, font_path: str | None, width=None):
    """Position de chaque mot d'un sous-titre animé (mêmes règles que l'aperçu).

    Renvoie None si le texte ne correspond plus à ses mots (texte modifié à la main)."""
    words = t.get("words") or []
    if not t.get("hl") or not words:
        return None
    width = width or _measure(font_path)
    boxed = t.get("box", True) is not False
    size = max(8, int(round(H * float(t.get("size") or 8) / 100)))
    text, size = fit_text(str(t["text"]), size, W, H, font_path, boxed, width=width)
    lines = [line.split(" ") for line in text.split("\n")]
    if sum(len(line) for line in lines) != len(words):
        return None
    pad = text_pad(size, boxed)
    adv = 1.2 * size
    widths = [width(" ".join(line), size) for line in lines]
    block_w, block_h = max(widths), len(lines) * adv
    x0 = pad + (W - block_w - 2 * pad) * float(t.get("x", 0.5))
    y0 = pad + (H - block_h - 2 * pad) * float(t.get("y", 0.85))
    try:
        from PIL import ImageFont
        asc, desc = ImageFont.truetype(font_path, size).getmetrics()
        fh = asc + desc
    except Exception:  # noqa: BLE001
        fh = size * 1.17
    out, n = [], 0
    for i, line in enumerate(lines):
        lx = x0 + (block_w - widths[i]) / 2
        for j, tok in enumerate(line):
            dx = width(" ".join(line[:j]) + " ", size) if j else 0.0
            w = words[n]
            out.append({"t": tok, "x": int(round(lx + dx)), "y": int(round(y0 + i * adv + (adv - fh) / 2)),
                        "s": float(w.get("s", 0)), "e": float(w.get("e", 0))})
            n += 1
    return {"size": size, "pad": pad, "boxed": boxed, "words": out,
            "box": (int(round(x0 - pad)), int(round(y0 - pad)), int(round(block_w + 2 * pad)), int(round(block_h + 2 * pad)))}


def word_filters(t: dict, k: int, W: int, H: int, font: str, wd: Path) -> list[str]:
    L = word_layout(t, W, H, font)
    if not L:
        return []
    S, E = float(t.get("start") or 0), float(t.get("end") or 0)
    size, color, hl = L["size"], _color(t.get("color")), _color(t.get("hl"))
    f = []
    if L["boxed"]:
        bx, by, bw, bh = L["box"]
        f.append(f"drawbox=x={bx}:y={by}:w={bw}:h={bh}:color=black@0.45:t=fill:enable='between(t,{S:.3f},{E:.3f})'")
    edge = "" if L["boxed"] else f":borderw={max(1, size // 18)}:bordercolor=black@0.8"
    for n, w in enumerate(L["words"]):
        tf = wd / f"mot{k}_{n}.txt"
        tf.write_text(w["t"], encoding="utf-8", newline="\n")
        a, b = S + w["s"], min(E, S + w["e"])
        base = (f"drawtext=fontfile={_esc_path(font)}:textfile={_esc_path(str(tf))}:expansion=none"
                f":fontsize={size}:x={w['x']}:y={w['y']}{edge}")
        # En blanc pendant tout le sous-titre, sauf quand il est prononcé : alors en couleur.
        f.append(f"{base}:fontcolor={color}:enable='between(t,{S:.3f},{E:.3f})*not(between(t,{a:.3f},{b:.3f}))'")
        if b > a:
            f.append(f"{base}:fontcolor={hl}:enable='between(t,{a:.3f},{b:.3f})'")
    return f


TEXT_MAX_W = 0.92   # un texte occupe au plus 92 % de la largeur de l'image…
TEXT_MAX_H = 0.85   # … et 85 % de sa hauteur


def line_gap(font_path: str | None, size: int, target: float) -> int:
    """Espace à ajouter entre deux lignes de drawtext pour obtenir une hauteur de ligne de
    « target » × la taille (comme l'aperçu). drawtext avance d'une ligne de la hauteur propre
    à la police (≈ 1,33 × la taille pour Segoe UI), d'où un écart souvent négatif."""
    try:
        from PIL import ImageFont
        h = ImageFont.truetype(font_path, size).font.height
    except Exception:  # noqa: BLE001
        h = round(size * 1.17)
    return int(round(target * size - h))


def text_pad(size: int, boxed: bool) -> int:
    """Débord du fond (ou du contour) autour du texte, en pixels."""
    return max(4, size // 4) if boxed else max(1, size // 18)


def _measure(font_path: str | None):
    """Fonction largeur(texte, taille) avec la vraie police, sinon une estimation."""
    try:
        from PIL import ImageFont
        cache: dict = {}

        def width(text: str, size: int) -> float:
            f = cache.get(size)
            if f is None:
                f = cache[size] = ImageFont.truetype(font_path, size)
            return f.getlength(text)
        if font_path:
            width("a", 10)
            return width
    except Exception:  # noqa: BLE001 - pas de Pillow ou police illisible
        pass
    return lambda text, size: 0.62 * size * len(text)


def _wrap_words(text: str, size: int, max_w: float, width) -> list[str]:
    out = []
    for para in text.replace("\r\n", "\n").split("\n"):
        cur = ""
        for word in para.split(" "):
            cand = word if not cur else cur + " " + word
            if cur and width(cand, size) > max_w:
                out.append(cur)
                cur = word
            else:
                cur = cand
        out.append(cur)
    return out


def fit_text(text: str, size: int, W: int, H: int, font_path: str | None = None, boxed: bool = True,
             width=None) -> tuple[str, int]:
    """Texte coupé en lignes qui tiennent dans la largeur de l'image, et taille réduite
    seulement si un mot seul (ou le nombre de lignes) ne tient pas."""
    width = width or _measure(font_path)
    for _ in range(40):
        pad = text_pad(size, boxed)
        max_w = W * TEXT_MAX_W - 2 * pad
        lines = _wrap_words(text, size, max_w, width)
        widest = max((width(line, size) for line in lines), default=0)
        height = len(lines) * size * 1.2 + 2 * pad
        if (widest <= max_w and height <= H * TEXT_MAX_H) or size <= 8:
            return "\n".join(lines), size
        k = min(max_w / widest if widest > max_w else 1, H * TEXT_MAX_H / height if height > H * TEXT_MAX_H else 1)
        size = max(8, min(size - 1, int(size * k)))
    return "\n".join(lines), size


def _color(c) -> str:
    c = str(c or "#ffffff").strip()
    if re.fullmatch(r"#[0-9a-fA-F]{6}", c):
        return "0x" + c[1:]
    return "white"


class Exporter:
    """Lance un export dans un fil d'exécution séparé et remonte la progression (0 à 1)."""

    def __init__(self, notify):
        self._notify = notify
        self._proc = None
        self._cancel = False
        self.busy = False

    def start(self, project: dict, out_path: str, **opts) -> None:
        if self.busy:
            raise ExportError("Un export est déjà en cours.")
        if not tools.ffmpeg():
            raise ExportError("FFmpeg n'est pas installé.")
        workdir = tempfile.mkdtemp(prefix="clap-export-")
        args, total = build_command(project, out_path, workdir=workdir, **opts)
        self.busy = True
        self._cancel = False
        threading.Thread(target=self._run, args=(args, total, out_path), daemon=True).start()

    def cancel(self) -> None:
        self._cancel = True
        p = self._proc
        if p and p.poll() is None:
            try:
                p.stdin and p.stdin.close()
            except OSError:
                pass
            p.terminate()

    def _run(self, args, total, out_path):
        import subprocess
        err_lines: list[str] = []
        tmp = Path(out_path)
        try:
            self._proc = proc = tools.popen(args, stdout=subprocess.PIPE, stderr=subprocess.PIPE)

            def read_err():
                for line in proc.stderr:
                    err_lines.append(line.decode("utf-8", "replace").rstrip())
                    del err_lines[:-30]
            t = threading.Thread(target=read_err, daemon=True)
            t.start()
            last = -1.0
            for raw in proc.stdout:
                line = raw.decode("utf-8", "replace").strip()
                if line.startswith("out_time_us=") or line.startswith("out_time_ms="):
                    try:
                        sec = int(line.split("=", 1)[1]) / 1_000_000
                    except ValueError:
                        continue
                    frac = min(0.999, max(0.0, sec / total)) if total else 0
                    if frac - last >= 0.005:
                        last = frac
                        self._notify("export", {"state": "progress", "progress": frac})
            proc.wait()
            t.join(timeout=2)
            if self._cancel:
                tmp.unlink(missing_ok=True)
                self._notify("export", {"state": "cancelled"})
            elif proc.returncode == 0 and tmp.exists():
                self._notify("export", {"state": "done", "path": str(tmp),
                                        "size": tmp.stat().st_size})
            else:
                msg = tools.killed_message("FFmpeg", proc.returncode) \
                    or next((ln for ln in reversed(err_lines) if ln.strip()), "erreur inconnue")
                self._notify("export", {"state": "error", "message": msg})
        except Exception as e:  # noqa: BLE001
            self._notify("export", {"state": "error", "message": str(e)})
        finally:
            self.busy = False
            self._proc = None
