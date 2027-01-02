/* Clap — interface de montage (aperçu, frise, réglages, export). */
"use strict";

const $ = (s) => document.querySelector(s);
const el = (tag, cls, html) => { const e = document.createElement(tag); if (cls) e.className = cls; if (html != null) e.innerHTML = html; return e; };
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const uid = () => Math.random().toString(36).slice(2, 10);
const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
const IMAGE_LEN = 4;
const FRAME = 1 / 30;

function fmt(t, dec = 1) {
  t = Math.max(0, t || 0);
  const h = Math.floor(t / 3600), m = Math.floor((t % 3600) / 60), s = t % 60;
  const ss = s.toFixed(dec).padStart(dec ? 3 + dec : 2, "0");
  return (h ? h + ":" + String(m).padStart(2, "0") : m) + ":" + ss;
}

/* ---------- Pont vers Python ---------- */
let api = null;
function bridge() {
  if (window.pywebview && window.pywebview.api) return window.pywebview.api;
  // Mode navigateur (développement, captures d'écran) : mêmes fonctions via le serveur local.
  const base = location.pathname.split("/ui/")[0];
  const call = (name) => (...args) => fetch(`${base}/api/${name}`, { method: "POST", body: JSON.stringify(args) })
    .then(async (r) => { const j = await r.json(); if (!r.ok) throw new Error(j.error); return j; });
  const poll = async () => {
    try {
      const evs = await call("_events")();
      for (const [e, d] of evs) window.clapEvent(e, d);
    } catch (_) { /* serveur arrêté */ }
    setTimeout(poll, 300);
  };
  setTimeout(poll, 300);
  return new Proxy({}, { get: (_, name) => call(name) });
}

/* ---------- État ---------- */
const S = {
  base: "",
  P: emptyProject(),
  path: null,           // fichier .clap
  sel: null,            // {type: "clip"|"music"|"text", id}
  t: 0,                 // tête de lecture (s)
  playing: false,
  pps: 40,              // pixels par seconde
  undo: [], redo: [],
  dirty: false,
  exportKind: "video",
};
function emptyProject() { return { format: 1, media: [], clips: [], music: [], texts: [], overlays: [] }; }
const M = (id) => S.P.media.find((m) => m.id === id);

function clipLen(c) {
  const m = M(c.media);
  if (!m) return 0;
  if (c.freeze) return Math.max(0.1, c.hold || 3);
  if (m.kind === "image") return Math.max(0.1, (c.out ?? IMAGE_LEN) - (c.in || 0));
  const sp = m.kind === "video" ? (c.speed || 1) : 1;
  return Math.max(0, ((c.out ?? m.duration) - (c.in || 0)) / sp);
}
function segments() {
  let t = 0;
  return S.P.clips.map((c, i) => { const len = clipLen(c); const s = { c, m: M(c.media), start: t, len, i }; t += len; return s; });
}
function mainLen() { return S.P.clips.reduce((a, c) => a + clipLen(c), 0); }
function musicEnd() { return S.P.music.reduce((a, m) => (m.off ? a : Math.max(a, (m.start || 0) + clipLen(m))), 0); }
function totalLen() { return Math.max(mainLen(), musicEnd()); }
function textEnd() { return S.P.texts.reduce((a, x) => (x.off ? a : Math.max(a, x.end || 0)), 0); }

/* ---------- Annuler / rétablir ---------- */
let lastCk = { key: null, at: 0 };
function checkpoint(key) {
  const now = Date.now();
  if (key && key === lastCk.key && now - lastCk.at < 900) { lastCk.at = now; return; }
  lastCk = { key, at: now };
  S.undo.push(JSON.stringify(S.P));
  if (S.undo.length > 200) S.undo.shift();
  S.redo = [];
}
function changed() {
  S.dirty = true;
  scheduleAutosave();
  renderAll();
}
function undo() {
  if (!S.undo.length) return;
  S.redo.push(JSON.stringify(S.P));
  S.P = JSON.parse(S.undo.pop());
  lastCk.key = null;
  validateSel(); changed();
}
function redo() {
  if (!S.redo.length) return;
  S.undo.push(JSON.stringify(S.P));
  S.P = JSON.parse(S.redo.pop());
  lastCk.key = null;
  validateSel(); changed();
}
function validateSel() {
  if (S.sel && !findSel()) S.sel = null;
}
function findSel() {
  if (!S.sel) return null;
  const list = { clip: S.P.clips, music: S.P.music, text: S.P.texts, overlay: S.P.overlays || [] }[S.sel.type];
  return list ? list.find((x) => x.id === S.sel.id) : null;
}
let autosaveTimer = 0;
function scheduleAutosave() {
  clearTimeout(autosaveTimer);
  autosaveTimer = setTimeout(() => api.autosave(S.P), 800);
}

/* ---------- Médias ---------- */
function mediaUrl(m, kind = "m") {
  const v = kind === "m" ? "" : `?v=${m._v || 0}`;
  return `${S.base}/${kind}/${m.id}${v}`;
}
const pendingMedia = new Map();
function addMedia(list) {
  const out = [];
  for (const info of list) {
    if (pendingMedia.has(info.id)) { Object.assign(info, pendingMedia.get(info.id)); info._v = 1; pendingMedia.delete(info.id); }
    const old = M(info.id);
    if (old) { Object.assign(old, info); out.push(old); } else { S.P.media.push(info); out.push(info); }
  }
  return out;
}
function handleImport(res, place) {
  if (!res) return;
  for (const e of res.errors || []) toast(`${e.name} : ${e.message}`, true);
  const added = res.added || [];
  if (!added.length) { renderAll(); return; }
  checkpoint();
  const items = addMedia(added);
  const wasEmpty = !S.P.clips.length && !S.P.music.length;
  if (place) placeMedia(items, place);
  else if (wasEmpty) placeMedia(items, { track: "auto" });
  changed();
  if (wasEmpty) { S.sel = null; fitZoom(); renderAll(); }
  toast(added.length === 1 ? `« ${added[0].name} » importé` : `${added.length} fichiers importés`);
}
/* Ajoute des médias à la frise : vidéos/images sur la piste principale, sons sur la piste son. */
function placeMedia(items, place) {
  let index = place.index ?? S.P.clips.length;
  let at = place.time ?? S.t;
  for (const m of items) {
    if (m.missing) continue;
    if (place.track === "overlay" && m.has_video) {
      const o = newOverlay(m, Math.max(0, at));
      S.P.overlays = S.P.overlays || [];
      S.P.overlays.push(o);
      relink(o);
      at += clipLen(o);
      S.sel = { type: "overlay", id: o.id };
      continue;
    }
    const toMusic = place.track === "music" ? m.has_audio : m.kind === "audio";
    if (toMusic) {
      const c = { id: uid(), media: m.id, start: Math.max(0, at), in: 0, out: m.duration, volume: 1, fade_in: 0, fade_out: 0 };
      S.P.music.push(c);
      at += clipLen(c);
      S.sel = { type: "music", id: c.id };
    } else if (m.has_video) {
      const c = m.kind === "image"
        ? { id: uid(), media: m.id, in: 0, out: IMAGE_LEN, fade_in: 0, fade_out: 0 }
        : { id: uid(), media: m.id, in: 0, out: m.duration, speed: 1, volume: 1, mute: false, fade_in: 0, fade_out: 0 };
      S.P.clips.splice(index++, 0, c);
      S.sel = { type: "clip", id: c.id };
    }
  }
}
async function importDialog() {
  const res = await api.pick_files();
  handleImport(res, null);
}
async function importPhotos() {
  toast("Choisis tes photos et vidéos dans Google Photos");
  const res = await api.pick_photos();
  handleImport(res, null);
}

/* ---------- Format, remplissage, volume des pistes ---------- */
const FIT_CSS = { remplir: "cover", etirer: "fill", suivre: "cover" };
/* « Suivre le visage » : centre du cadre à l'instant ts de la source (trajet lissé). */
function followAt(path, ts) {
  if (!path || !path.length) return [0.5, 0.5];
  if (ts <= path[0][0]) return [path[0][1], path[0][2]];
  for (let i = 0; i < path.length - 1; i++) {
    const a = path[i], b = path[i + 1];
    if (ts >= a[0] && ts <= b[0]) { const k = b[0] > a[0] ? (ts - a[0]) / (b[0] - a[0]) : 0; return [a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k]; }
  }
  const z = path[path.length - 1];
  return [z[1], z[2]];
}
/* Décalage de l'image agrandie (en fractions de ce qui dépasse), comme le recadrage de l'export. */
function followOffset(c, m, ts) {
  const [W, H] = stageSize();
  const k = Math.max(W / m.width, H / m.height), SW = m.width * k, SH = m.height * k;
  const [cx, cy] = followAt(c.follow, ts);
  const px = SW > W + 1 ? clamp(cx * SW - W / 2, 0, SW - W) / (SW - W) : 0.5;
  const py = SH > H + 1 ? clamp(cy * SH - H / 2, 0, SH - H) / (SH - H) : 0.5;
  return [px, py];
}
const FORMATS_PRESET = [
  ["auto", "Comme la 1re vidéo", null],
  ["16:9", "Paysage 16:9 (1920 × 1080)", [1920, 1080]],
  ["9:16", "Portrait 9:16 (1080 × 1920) — Shorts, Reels, TikTok", [1080, 1920]],
  ["1:1", "Carré 1:1 (1080 × 1080)", [1080, 1080]],
  ["4:5", "Portrait 4:5 (1080 × 1350)", [1080, 1350]],
  ["4:3", "4:3 (1440 × 1080)", [1440, 1080]],
  ["21:9", "Cinéma 21:9 (2560 × 1080)", [2560, 1080]],
];
const CANVAS_CARDS = [
  ["auto", "Comme la 1re vidéo", null, ""],
  ["16:9", "Paysage 16:9", [1920, 1080], "YouTube, TV"],
  ["9:16", "Portrait 9:16", [1080, 1920], "Shorts, Reels, TikTok"],
  ["1:1", "Carré 1:1", [1080, 1080], "Instagram"],
  ["4:5", "Portrait 4:5", [1080, 1350], "Instagram"],
  ["4:3", "4:3", [1440, 1080], "Ancien format"],
  ["21:9", "Cinéma 21:9", [2560, 1080], "Panoramique"],
];
let cvChoice = null;  // [largeur, hauteur] ou null (= comme la 1re vidéo)
function autoSize() {
  const first = segments().find((s) => s.m && s.m.width && s.m.height);
  return first ? [first.m.width, first.m.height] : [1920, 1080];
}
function openCanvas() {
  pause();
  cvChoice = S.P.canvas ? [S.P.canvas.w, S.P.canvas.h] : null;
  const box = $("#cvPresets");
  box.innerHTML = "";
  for (const [k, name, size, hint] of CANVAS_CARDS) {
    const [w, h] = size || autoSize();
    const b = el("button", "cv-card");
    b.dataset.k = k;
    const sc = 30 / Math.max(w, h);
    b.innerHTML = `<span class="ico"><i style="width:${Math.round(w * sc * 1.2)}px;height:${Math.round(h * sc)}px"></i></span>`
      + `<span>${esc(name)}</span><small>${w} × ${h}${hint ? " · " + esc(hint) : ""}</small>`;
    b.onclick = () => { cvChoice = size ? [...size] : null; updateCanvasDlg(); };
    box.appendChild(b);
  }
  // Raccourcis : la taille de chaque vidéo ou photo différente de la frise.
  const elems = $("#cvElems");
  elems.innerHTML = "";
  const seen = new Set();
  for (const sg of segments()) {
    const key = sg.m.width + "x" + sg.m.height;
    if (!sg.m.width || seen.has(key)) continue;
    seen.add(key);
    const b = btn(`Taille de « ${sg.m.name} » (${sg.m.width} × ${sg.m.height})`, () => { cvChoice = [sg.m.width, sg.m.height]; updateCanvasDlg(); });
    elems.appendChild(b);
  }
  if (seen.size) elems.prepend(el("span", "muted", "Ou la taille d'un élément de la frise :"));
  updateCanvasDlg();
  $("#canvasDlg").hidden = false;
  $("#cvW").focus();
}
function updateCanvasDlg(fromInput) {
  const [w, h] = cvChoice || autoSize();
  if (!fromInput) { $("#cvW").value = w; $("#cvH").value = h; }
  const key = !cvChoice ? "auto" : (CANVAS_CARDS.find((c) => c[2] && c[2][0] === cvChoice[0] && c[2][1] === cvChoice[1]) || [null])[0];
  document.querySelectorAll(".cv-card").forEach((c) => c.classList.toggle("on", c.dataset.k === key));
  const sc = 46 / Math.max(w, h, 1);
  Object.assign($("#cvShape").style, { width: Math.max(4, w * sc) + "px", height: Math.max(4, h * sc) + "px" });
  const g = (a, b) => (b ? g(b, a % b) : a);
  const d = g(Math.round(w), Math.round(h)) || 1;
  const ratio = w && h ? `${Math.round(w / d)}:${Math.round(h / d)}` : "";
  $("#cvNote").textContent = w && h ? `${w} × ${h} px · ${w > h ? "paysage" : w < h ? "portrait" : "carré"}${ratio.length < 10 ? " · " + ratio : ""}`
    + " · tailles paires, de 16 à 3840 px" : "";
}
function readCanvasInputs() {
  const w = Math.round(+$("#cvW").value), h = Math.round(+$("#cvH").value);
  if (w >= 16 && h >= 16) cvChoice = [Math.min(3840, w), Math.min(3840, h)];
  updateCanvasDlg(true);
}
function applyCanvas() {
  readCanvasInputs();
  const w = +$("#cvW").value, h = +$("#cvH").value;
  if (!(w >= 16 && h >= 16 && w <= 3840 && h <= 3840)) return toast("Largeur et hauteur : entre 16 et 3840 pixels", true);
  $("#canvasDlg").hidden = true;
  if (!cvChoice) setCanvas(null); else setCanvas(cvChoice[0], cvChoice[1]);
  if (!$("#exportDlg").hidden) updateExportSummary();
}
function setCanvas(w, h, label) {
  checkpoint();
  if (!w) delete S.P.canvas; else S.P.canvas = { w: Math.round(w / 2) * 2, h: Math.round(h / 2) * 2, label };
  changed();
  toast(w ? `Format du montage : ${S.P.canvas.w} × ${S.P.canvas.h}` : "Format du montage : comme la 1re vidéo");
  if (w && h > w && segments().some((sg) => sg.m.kind === "video" && sg.m.width > sg.m.height && sg.c.fit !== "suivre"))
    setTimeout(() => toast("Astuce : sur une vidéo en paysage, « 🎯 Suivre le visage » (panneau de droite) la recadre automatiquement"), 600);
}
function trackVol(k) {
  const t = (S.P.tracks || {})[k] || {};
  return t.mute ? 0 : (t.volume ?? 1);
}
function setTrack(k, patch, key) {
  checkpoint(key);
  S.P.tracks = S.P.tracks || {};
  S.P.tracks[k] = Object.assign({ volume: 1, mute: false }, S.P.tracks[k], patch);
  S.dirty = true; scheduleAutosave();
  showFrame(S.t, false); syncMusic(S.playing);
}
/* Séparer le son d'une vidéo : il passe sur la piste Son, la vidéo devient muette. */
function detachAudio(c) {
  const seg = segments().find((x) => x.c.id === c.id);
  if (!seg || !seg.m.has_audio) return;
  if ((c.speed || 1) !== 1) return toast("Remets la vitesse sur « Normale » avant de séparer le son", true);
  checkpoint();
  const mu = { id: uid(), media: c.media, start: seg.start, in: c.in || 0, out: c.out ?? seg.m.duration,
    volume: c.mute ? 1 : (c.volume ?? 1), fade_in: c.fade_in || 0, fade_out: c.fade_out || 0, from_video: c.id };
  S.P.music.push(mu);
  relink(mu);  // le son séparé suit sa vidéo
  c.mute = true;
  c.detached = mu.id;
  S.sel = { type: "music", id: mu.id };
  changed();
  toast("Le son est maintenant sur la piste Son : déplace-le, coupe-le ou règle son volume à part");
}

/* ---------- Anonymisation : flou des visages, voix robot ---------- */
const VOICES = [[undefined, "Normale"], ["grave", "Grave"], ["tresgrave", "Très grave"], ["aigu", "Aiguë"]];
const faceCache = {};   // résultats d'analyse par média
let facesFor = null;    // élément en cours de réglage
function voiceSrc(m, voice) {
  m._voices = m._voices || {};
  if (m._voices[voice] === true) return `${S.base}/r/${m.id}.${voice}`;
  if (m._voices[voice] !== "wait") {
    m._voices[voice] = "wait";
    api.voice_preview(m.id, voice).then((r) => {
      if (r.ready) { m._voices[voice] = true; syncMusic(S.playing); }
      else toast("Préparation de la voix robot pour l'aperçu…");
    });
  }
  return null;
}
/* Son « voix robot » des vidéos : joué à part, calé sur la vidéo. */
function syncVoices(playing) {
  const seg = segAt(S.t);
  const want = new Set();
  for (const sg of segments()) {
    if (!sg.c.voice || !sg.m.has_audio || sg.c.mute) continue;
    const key = "v:" + sg.c.id;
    want.add(key);
    const src = voiceSrc(sg.m, sg.c.voice);
    let a = audios.get(key);
    if (!src) { if (a && !a.paused) a.pause(); continue; }
    if (!a) { a = new Audio(); a.preload = "auto"; audios.set(key, a); }
    if (a.dataset.src !== src) { a.src = src; a.dataset.src = src; }
    const here = seg && seg.c.id === sg.c.id;
    a.volume = clamp((sg.c.volume ?? 1) * trackVol("video"), 0, 1);
    a.playbackRate = sg.c.speed || 1;
    if (playing && here) {
      const target = (sg.c.in || 0) + (S.t - sg.start) * (sg.c.speed || 1);
      if (Math.abs(a.currentTime - target) > 0.25) try { a.currentTime = target; } catch (_) { /* */ }
      if (a.paused) a.play().catch(() => {});
    } else if (!a.paused) a.pause();
  }
  for (const [k, a] of audios) if (k.startsWith("v:") && !want.has(k)) { a.pause(); audios.delete(k); }
}
/* Recadrage d'un élément (fractions de l'image d'origine), null s'il n'y en a pas (= export.crop_box). */
function cropOf(c) {
  const r = c && c.crop;
  if (!r || (r.w >= 0.999 && r.h >= 0.999)) return null;
  return r;
}
/* Taille d'un élément une fois recadré (en pixels de la source). */
function dims(c, m) {
  const r = cropOf(c);
  if (!r) return [m.width, m.height];
  return [Math.max(2, Math.round(m.width * r.w)), Math.max(2, Math.round(m.height * r.h))];
}
/* Position de l'image de la vidéo dans le cadre de l'aperçu (selon Entière / Remplir / Étirer).
   Avec un recadrage, c'est la partie gardée qui est placée dans le cadre (x, y : coin de l'image entière). */
function videoRect(c, m, ts) {
  const st = $("#stage"), SW = st.clientWidth, SH = st.clientHeight;
  const cr = cropOf(c), [cw, ch] = dims(c, m);
  const kx0 = SW / cw, ky0 = SH / ch;
  let kx, ky;
  if (c.fit === "etirer") { kx = kx0; ky = ky0; } else { kx = ky = (c.fit === "remplir" || c.fit === "suivre" ? Math.max : Math.min)(kx0, ky0); }
  let [px, py] = [0.5, 0.5];
  if (c.fit === "suivre" && c.follow && !cr) [px, py] = followOffset(c, m, ts ?? c.in ?? 0);
  const ox = cr ? cr.x * m.width : 0, oy = cr ? cr.y * m.height : 0;
  return { x: (SW - cw * kx) * px - ox * kx, y: (SH - ch * ky) * py - oy * ky, kx, ky, cr };
}
/* Aperçu d'un élément recadré : l'image entière est placée en pixels et seule la partie gardée est visible. */
function placeCropped(node, c, m) {
  const cr = cropOf(c);
  if (!cr || !m.width) {
    if (node.dataset.crop) { Object.assign(node.style, { left: "", top: "", width: "", height: "", clipPath: "" }); delete node.dataset.crop; }
    return false;
  }
  const r = videoRect(c, m), w = m.width * r.kx, h = m.height * r.ky;
  node.dataset.crop = "1";
  Object.assign(node.style, { objectFit: "fill", objectPosition: "", left: r.x + "px", top: r.y + "px", width: w + "px", height: h + "px",
    clipPath: `inset(${cr.y * h}px ${(1 - cr.x - cr.w) * w}px ${(1 - cr.y - cr.h) * h}px ${cr.x * w}px)` });
  return true;
}
function boxAt(samples, t) {
  const PAD = 0.3, GAP = 1.0;
  if (!samples.length || t < samples[0][0] - PAD || t > samples[samples.length - 1][0] + PAD) return null;
  if (t <= samples[0][0]) return samples[0].slice(1);
  for (let i = 0; i < samples.length - 1; i++) {
    const a = samples[i], b = samples[i + 1];
    if (t >= a[0] && t <= b[0]) {
      if (b[0] - a[0] > GAP + 1e-6) return t - a[0] <= PAD ? a.slice(1) : b[0] - t <= PAD ? b.slice(1) : null;
      const k = b[0] > a[0] ? (t - a[0]) / (b[0] - a[0]) : 0;
      return [1, 2, 3, 4].map((j) => a[j] + (b[j] - a[j]) * k);
    }
  }
  return samples[samples.length - 1].slice(1);
}
function renderBlur() {
  const layer = $("#blurLayer");
  layer.innerHTML = "";
  const seg = segAt(S.t);
  if (!seg || !seg.c.blur || !seg.c.blur.tracks?.length || !seg.m.width) return;
  const { c, m } = seg;
  const r = videoRect(c, m, ts);
  const ts = c.freeze ? (c.in || 0) : (c.in || 0) + (S.t - seg.start) * (c.speed || 1);
  const mg = c.blur.margin ?? 0.35;
  for (const tr of c.blur.tracks) {
    const smp = tr.samples || [];
    const b = m.kind === "image" ? smp[0]?.slice(1) : boxAt(smp, ts);
    if (!b) continue;
    const oval = c.blur.shape !== "rectangle";
    const mg2 = mg + (oval ? 0.1 : 0);
    const cw = Math.min(m.width, Math.max(...smp.map((x) => x[3])) * m.width * (1 + 2 * mg2));
    const ch = Math.min(m.height, Math.max(...smp.map((x) => x[4])) * m.height * (1.2 + 2 * mg2));
    const cx = (b[0] + b[2] / 2) * m.width, cy = (b[1] + b[3] * 0.4) * m.height;
    const x = clamp(cx - cw / 2, 0, m.width - cw), y = clamp(cy - ch / 2, 0, m.height - ch);
    const d = el("div", "blurbox" + (oval ? " oval" : "") + (S.sel?.id === c.id ? " sel" : ""));
    Object.assign(d.style, { left: r.x + x * r.kx + "px", top: r.y + y * r.ky + "px", width: cw * r.kx + "px", height: ch * r.ky + "px" });
    d.style.setProperty("--bl", Math.max(6, Math.min(cw * r.kx, ch * r.ky) / (c.blur.strength === "leger" ? 16 : 7)) + "px");
    layer.appendChild(d);
  }
}
let facesMode = "blur";
async function openFollow(item) {
  const m = M(item.media);
  facesFor = item.id;
  facesMode = "follow";
  if (faceCache[m.id]) return finishFollow();
  $("#facesDlg").hidden = false;
  $("#facesRun").hidden = false; $("#facesChoose").hidden = true;
  $("#facesBar").style.width = "0%"; $("#facesText").textContent = "Recherche du visage à suivre…";
  const r = await api.faces_analyse(m.id);
  if (!r.ok) { $("#facesDlg").hidden = true; toast(r.message, true); }
}
async function finishFollow() {
  $("#facesDlg").hidden = true;
  facesMode = "blur";
  const item = S.P.clips.find((c) => c.id === facesFor);
  if (!item) return;
  const path = await api.faces_follow(item.media);
  if (!path.length) return toast("Aucun visage trouvé dans cette vidéo : rien à suivre", true);
  checkpoint();
  item.fit = "suivre";
  item.follow = path;
  changed();
  toast("Le cadre suit maintenant le visage principal");
}
async function openFaces(item) {
  const m = M(item.media);
  facesFor = item.id;
  facesMode = "blur";
  $("#facesDlg").hidden = false;
  if (faceCache[m.id]) return showFaces(faceCache[m.id]);
  $("#facesRun").hidden = false; $("#facesChoose").hidden = true;
  $("#facesBar").style.width = "0%"; $("#facesText").textContent = "Démarrage…";
  const r = await api.faces_analyse(m.id);
  if (!r.ok) { $("#facesDlg").hidden = true; toast(r.message, true); }
}
function onFaces(d) {
  if (d.state === "progress") {
    const [a, b] = d.step === "download" ? [0, 0.4] : [0.4, 1];
    $("#facesBar").style.width = ((a + (b - a) * d.progress) * 100).toFixed(1) + "%";
    $("#facesText").textContent = d.text;
  } else if (d.state === "done") {
    faceCache[d.media] = d.result;
    if (facesMode === "follow") finishFollow();
    else if (!$("#facesDlg").hidden) showFaces(d.result);
  } else if (d.state === "cancelled") {
    $("#facesDlg").hidden = true;
  } else if (d.state === "error") {
    $("#facesDlg").hidden = true;
    toast("Recherche des visages impossible : " + d.message, true);
  }
}
function showFaces(res) {
  const item = S.P.clips.find((c) => c.id === facesFor);
  if (!item) { $("#facesDlg").hidden = true; return; }
  const m = M(item.media);
  $("#facesRun").hidden = true; $("#facesChoose").hidden = false;
  const a = item.in || 0, b = m.kind === "image" ? 1e9 : item.freeze ? a : (item.out ?? m.duration);
  // Seulement les visages présents dans l'extrait utilisé.
  const tracks = res.tracks.filter((t) => m.kind === "image" || (t.end >= a - 0.3 && t.start <= b + 0.3));
  const chosen = new Set((item.blur?.tracks || []).map((t) => t.id));
  const fresh = !item.blur;
  const list = $("#facesList");
  list.innerHTML = "";
  $("#facesIntro").textContent = tracks.length
    ? `${tracks.length} visage${tracks.length > 1 ? "s" : ""} trouvé${tracks.length > 1 ? "s" : ""}. Coche ceux à flouter (par exemple une seule personne) :`
    : "Aucun visage trouvé dans cet extrait.";
  for (const t of tracks) {
    const on = fresh || chosen.has(t.id);
    const btn_ = el("button", "face" + (on ? " on" : ""));
    btn_.dataset.id = t.id;
    btn_.innerHTML = `<img src="${t.thumb || ""}" alt=""><span class="ck">${on ? "☑ Flouter" : "☐ Garder"}</span>`
      + (m.kind === "image" ? "" : `<span>${fmt(Math.max(a, t.start), 0)} → ${fmt(Math.min(b, t.end), 0)}</span>`);
    btn_.onclick = () => { const v = !btn_.classList.contains("on"); btn_.classList.toggle("on", v); btn_.querySelector(".ck").textContent = v ? "☑ Flouter" : "☐ Garder"; };
    list.appendChild(btn_);
  }
  $("#facesMargin").value = item.blur?.margin ?? 0.35;
  const shp = item.blur?.shape || "ovale";
  document.querySelectorAll("#facesShape button").forEach((x) => x.classList.toggle("on", x.dataset.v === shp));
  const stg = item.blur?.strength || "fort";
  document.querySelectorAll("#facesStrength button").forEach((x) => x.classList.toggle("on", x.dataset.v === stg));
  $("#facesApply").disabled = !tracks.length;
}
function applyFaces() {
  const item = S.P.clips.find((c) => c.id === facesFor);
  const res = faceCache[item && item.media];
  if (!item || !res) return;
  const ids = new Set([...document.querySelectorAll("#facesList .face.on")].map((x) => x.dataset.id));
  checkpoint();
  const tracks = res.tracks.filter((t) => ids.has(t.id)).map((t) => ({ id: t.id, start: t.start, end: t.end, samples: t.samples }));
  if (tracks.length) {
    item.blur = { tracks, margin: +$("#facesMargin").value, strength: document.querySelector("#facesStrength .on")?.dataset.v || "fort",
      shape: document.querySelector("#facesShape .on")?.dataset.v || "ovale" };
  } else delete item.blur;
  $("#facesDlg").hidden = true;
  changed();
  toast(tracks.length ? `${tracks.length} visage${tracks.length > 1 ? "s" : ""} flouté${tracks.length > 1 ? "s" : ""}` : "Aucun visage flouté");
}
function anonSection(box, item, isClip, m) {
  const sec = el("div", "anon");
  sec.appendChild(el("h4", "", "Anonymiser"));
  if (isClip && m.has_video) {
    const r = el("div", "row");
    const n = item.blur?.tracks?.length || 0;
    if (n) {
      r.appendChild(btn("🙈 Modifier", () => openFaces(item), "Choisir d'autres visages, la taille de la zone ou la force du flou"));
      r.appendChild(btn("Retirer le flou", () => { checkpoint(); delete item.blur; changed(); }));
    } else {
      r.appendChild(btn("🙈 Flouter des visages", () => openFaces(item), "Trouve les visages et les floute en suivant leurs mouvements"));
    }
    sec.appendChild(field(n ? `Visages : ${n} flouté${n > 1 ? "s" : ""}` : "Visages", r));
  }
  if (m.has_audio) {
    const chips = el("div", "chips");
    for (const [v, n] of item.voice === "robot" ? [...VOICES, ["robot", "Robot"]] : VOICES) {
      const b = btn(n, () => { checkpoint(); if (v) item.voice = v; else delete item.voice; changed(); syncMusic(S.playing); });
      if ((item.voice || undefined) === v) b.classList.add("on");
      chips.appendChild(b);
    }
    sec.appendChild(field("Voix déguisée (hauteur changée)", chips));
  }
  if (sec.children.length > 1) box.appendChild(sec);
}

/* ---------- Mode fun : faux reportage, documentaire, bande-annonce, télé-achat, « À suivre… » ---------- */
let funFor = null, funVoice = null, funGenre = "sordide", funSt = null;
const FUN_EXAMPLE = "Ce jour-là, rien ne laissait présager le drame. Dans ce quartier d'ordinaire si paisible, les voisins sont encore sous le choc. Comment en est-on arrivé là ? Les images que vous allez découvrir sont glaçantes.";
const GENRES = {
  sordide: { icon: "🔪", name: "Faits divers", voice: "henri", kicker: "FAIT DIVERS", title: "Drame à la plage : les voisins sous le choc",
    example: FUN_EXAMPLE, banner: "jt", bannerLabel: "Bandeau façon journal télévisé", music: "Musique angoissante",
    fx: "sordide", fxLabel: "Image figée en noir et blanc, zoom lent", done: "Reportage prêt" },
  docu: { icon: "🦁", name: "Documentaire animalier", voice: "remy", kicker: "", title: "Le grand voyage",
    example: "Dans la chaleur de l'après-midi, le spécimen s'aventure hors de son territoire. Prudent, il observe chaque mouvement. Car ici, la moindre erreur peut coûter cher. Et pourtant, ce qui va suivre est un spectacle rare.",
    banner: "docu", bannerLabel: "Titre façon documentaire", music: "Musique douce (harpe)", fx: "docu", fxLabel: "Image figée aux couleurs chaudes, zoom lent", done: "Documentaire prêt" },
  trailer: { icon: "🎬", name: "Bande-annonce", voice: "henri", kicker: "", title: "Le Dernier Rempart",
    example: "Dans un monde où plus rien n'est sûr… Un homme… va devoir faire un choix. Cet été… préparez-vous… à l'impensable.",
    banner: "title", bannerLabel: "Grand titre du film à la fin", music: "Musique épique (cuivres)", fx: "trailer", fxLabel: "Bandes noires cinémascope, couleurs de cinéma", done: "Bande-annonce prête" },
  pub: { icon: "📺", name: "Télé-achat", voice: "vivienne", kicker: "OFFRE EXCEPTIONNELLE", title: "Seulement 19,99 € !",
    example: "Vous en avez assez de vos vidéos ennuyeuses ? Ne cherchez plus ! Voici la solution révolutionnaire qui va changer votre vie. Mais attendez, ce n'est pas tout ! Appelez vite, les stocks sont limités !",
    banner: "pub", bannerLabel: "Bandeau promo jaune", music: "Musique entraînante", fx: "pub", fxLabel: "Couleurs saturées, zoom lent", done: "Pub prête" },
  scratch: { icon: "💿", name: "Arrêt sur image", voice: "remy", kicker: "", title: "Quelques heures plus tôt…", atPlayhead: true,
    example: "Oui, c'est moi. Vous vous demandez sûrement comment j'en suis arrivé là… Eh bien, pour le comprendre, il faut remonter un peu en arrière.",
    banner: "card", bannerLabel: "Carton « Quelques heures plus tôt… »", music: "Bruit de disque rayé", fx: "scratch", fxLabel: "Image figée, léger zoom", done: "Arrêt sur image prêt" },
  asuivre: { icon: "⏸", name: "« À suivre… »", atPlayhead: true, noVoice: true, kicker: "", title: "À SUIVRE…",
    banner: "asuivre", bannerLabel: "Bandeau « À suivre… »", music: "Riff de basse funky", fx: "asuivre", fxLabel: "Image figée en sépia", done: "« À suivre… » prêt" },
};
async function openFun(item) {
  const sg = item ? segments().find((x) => x.c.id === item.id) : segAt(S.t);
  if (!sg || sg.m.kind !== "video" || sg.c.freeze) return toast("Sélectionne d'abord une vidéo dans la frise (ou place la tête de lecture dessus)", true);
  pause();
  funFor = sg.c.id;
  funSt = await api.fun_status();
  const g = $("#funGenres");
  g.innerHTML = "";
  for (const [k, G] of Object.entries(GENRES)) {
    const b = el("button", "", `<span class="ic">${G.icon}</span><span>${esc(G.name)}</span>`);
    b.dataset.g = k;
    b.onclick = () => setFunGenre(k, true);
    g.appendChild(b);
  }
  $("#funBanner").onchange = () => document.querySelectorAll(".fun-b").forEach((x) => (x.hidden = !$("#funBanner").checked || (x.classList.contains("fun-k") && !GENRES[funGenre].kicker)));
  setFunGenre(funGenre, false);
  $("#funChoose").hidden = false; $("#funRun").hidden = true;
  $("#funDlg").hidden = false;
}
function setFunGenre(k, reset) {
  const G = GENRES[k], sg = segments().find((x) => x.c.id === funFor);
  const changedGenre = k !== funGenre;
  funGenre = k;
  document.querySelectorAll("#funGenres button").forEach((b) => b.classList.toggle("on", b.dataset.g === k));
  $("#funH").textContent = `${G.icon} Mode fun : ${G.name}`;
  if (reset || changedGenre || !$("#funTitle").value) { $("#funTitle").value = G.title; $("#funKicker").value = G.kicker; $("#funText").value = ""; }
  $("#funText").placeholder = G.example || "";
  $("#funBannerLabel").textContent = G.bannerLabel;
  $("#funMusicLabel").textContent = G.music;
  $("#funFxLabel").textContent = G.fxLabel;
  document.querySelectorAll(".fun-voice").forEach((x) => (x.hidden = !!G.noVoice));
  $("#funBanner").onchange();
  $("#funFor").textContent = k === "asuivre"
    ? `« ${sg?.m.name} » se fige à la tête de lecture (${fmt(S.t)}), en sépia, sur un riff funky. La suite de cette vidéo est retirée.`
    : k === "scratch"
      ? `« ${sg?.m.name} » se fige à la tête de lecture (${fmt(S.t)}) sur un bruit de disque rayé, ta voix off parle, puis la vidéo repart du début.`
      : `Illustration : « ${sg?.m.name} », figée pendant que la voix parle, puis la vidéo est jouée.`;
  // Voix conseillée pour le genre (si elle existe).
  if (reset || !funVoice) funVoice = funSt.voices.some((v) => v.id === G.voice) ? G.voice : funSt.default;
  const box = $("#funVoices");
  box.innerHTML = "";
  for (const v of funSt.voices) {
    const b = btn(v.label, () => { funVoice = v.id; box.querySelectorAll("button").forEach((x) => x.classList.toggle("on", x === b)); updateFunNote(funSt); });
    b.classList.toggle("on", v.id === funVoice);
    box.appendChild(b);
  }
  $("#funGo").textContent = G.atPlayhead ? "Figer la vidéo ici" : "Générer";
  updateFunNote(funSt);
}
function updateFunNote(st) {
  if (GENRES[funGenre].noVoice) { $("#funNote").textContent = "Place la tête de lecture au moment où la vidéo doit se figer."; return; }
  if (GENRES[funGenre].atPlayhead) $("#funNote").textContent = "Place la tête de lecture au moment où la vidéo doit se figer. ";
  const v = st.voices.find((x) => x.id === funVoice);
  const pre = GENRES[funGenre].atPlayhead ? "Place la tête de lecture au moment où la vidéo doit se figer. " : "";
  if (v && v.online) {
    $("#funNote").textContent = pre + "Voix naturelle en ligne (gratuite) : il faut Internet.";
    return;
  }
  const need = [];
  if (st.android && v && v.ready) { $("#funNote").textContent = pre + "Voix de synthèse du téléphone : hors ligne, rien à télécharger."; return; }
  if (!st.piper) need.push("la synthèse vocale Piper (≈ 20 Mo)");
  if (v && !v.ready) need.push(`la voix « ${v.label} » (≈ 60 Mo)`);
  $("#funNote").textContent = need.length ? `La première fois, Clap télécharge ${need.join(" et ")}, une seule fois. Tout se fait ensuite sur ${S.android ? "le téléphone" : "l'ordinateur"}.` : "La voix est prête.";
}
async function startFun() {
  const G = GENRES[funGenre];
  if (G.atPlayhead) {
    const sg = segments().find((x) => x.c.id === funFor);
    if (!sg || S.t <= sg.start + 0.2 || S.t >= sg.start + sg.len - 0.05) return toast("Place la tête de lecture sur la vidéo, au moment où elle doit se figer", true);
  }
  const text = $("#funText").value.trim() || G.example || "";
  const r = await api.fun_generate(text, funVoice, $("#funAmbiance").checked, funGenre);
  if (!r.ok) return toast(r.message, true);
  $("#funChoose").hidden = true; $("#funRun").hidden = false; bgNote("#funRun");
  $("#funBar").style.width = "0%"; $("#funRunText").textContent = "Démarrage…";
}
function onFun(d) {
  if (d.state === "progress") {
    $("#funBar").style.width = (d.progress * 100).toFixed(1) + "%";
    $("#funRunText").textContent = d.text;
  } else if (d.state === "done") {
    $("#funDlg").hidden = true;
    if (d.genre === "asuivre") applyASuivre(d); else if (d.genre === "scratch") applyScratch(d); else applyFun(d);
  } else if (d.state === "cancelled") {
    $("#funDlg").hidden = true;
  } else if (d.state === "error") {
    $("#funChoose").hidden = false; $("#funRun").hidden = true;
    toast("Mode fun impossible : " + d.message, true);
  }
}
function funBanner(G, start, end) {
  if (!$("#funBanner").checked) return null;
  const title = $("#funTitle").value.trim() || G.title;
  if (G.banner === "title")  // bande-annonce : grand titre au centre, à la fin
    return { id: uid(), text: title.toUpperCase(), start: Math.max(start, end - 2.8), end, size: 11, x: 0.5, y: 0.5, color: "#ffffff", box: false, auto: "fun" };
  return { id: uid(), kind: "bandeau", style: G.banner, text: title, kicker: $("#funKicker").value.trim(), start: start + 0.4, end: end - 0.2, auto: "fun" };
}
function applyFun(d) {
  const sg = segments().find((x) => x.c.id === funFor);
  if (!sg) return;
  const G = GENRES[d.genre] || GENRES.sordide;
  checkpoint();
  const [voice, amb] = addMedia([d.voice, ...(d.ambiance ? [d.ambiance] : [])]);
  const L = Math.round((d.duration + 0.6) * 100) / 100;
  const start = sg.start;
  // Ce qui était placé à partir de la vidéo est décalé pour rester calé sur elle.
  for (const mu of S.P.music) if ((mu.start || 0) >= start - 1e-6) mu.start = (mu.start || 0) + L;
  for (const x of S.P.texts) if (x.start >= start - 1e-6) { x.start += L; x.end += L; }
  const ill = { id: uid(), media: sg.c.media, in: sg.c.in || 0, freeze: true, hold: L, fit: sg.c.fit, fun: true };
  // L'anonymisation de la vidéo s'applique aussi à son image figée (flou des visages).
  if (sg.c.blur) ill.blur = JSON.parse(JSON.stringify(sg.c.blur));
  if ($("#funEffect").checked) ill.fx = G.fx;
  S.P.clips.splice(sg.i, 0, ill);
  S.P.music.push({ id: uid(), media: voice.id, start, in: 0, out: voice.duration, volume: 1.3, fade_in: 0, fade_out: 0, fun: true });
  if (amb) S.P.music.push({ id: uid(), media: amb.id, start, in: 0, out: amb.duration, volume: 0.8, fade_in: 0, fade_out: 0, fun: true });
  const ban = funBanner(G, start, start + L);
  if (ban) S.P.texts.push(ban);
  // Voix, musique et habillage suivent l'image figée.
  for (const x of [...S.P.music, ...S.P.texts]) if (x.fun || x.auto === "fun") if (!x.lk) relink(x);
  S.sel = { type: "clip", id: ill.id };
  changed();
  seek(start);
  toast(`${G.done} : appuie sur Espace pour le regarder`);
}
/* Mème « arrêt sur image » : un peu avant le moment choisi, scratch, image figée et voix off
   (« Vous vous demandez sûrement comment j'en suis arrivé là… »), carton, puis toute la vidéo. */
function applyScratch(d) {
  const sg = segments().find((x) => x.c.id === funFor);
  if (!sg) return;
  const G = GENRES.scratch;
  checkpoint();
  const [voice, sc] = addMedia([d.voice, ...(d.ambiance ? [d.ambiance] : [])]);
  const t = clamp(S.t, sg.start + 0.3, sg.start + sg.len - 0.05);
  const lead = Math.min(1.5, t - sg.start);
  const leadClip = { ...JSON.parse(JSON.stringify(sg.c)), id: uid(), in: toLocal(sg, t - lead), out: toLocal(sg, t), fade_out: 0, fun: true };
  delete leadClip.detached;
  const hold = Math.round((voice.duration + 1.2) * 100) / 100;
  const ill = { id: uid(), media: sg.c.media, in: toLocal(sg, t), freeze: true, hold, fit: sg.c.fit, fun: true };
  if (sg.c.follow) ill.follow = sg.c.follow;
  if (sg.c.blur) ill.blur = JSON.parse(JSON.stringify(sg.c.blur));
  if ($("#funEffect").checked) ill.fx = G.fx;
  const inserted = lead + hold, start = sg.start;
  for (const mu of S.P.music) if (!mu.lk && (mu.start || 0) >= start - 1e-6) mu.start = (mu.start || 0) + inserted;
  for (const x of S.P.texts) if (!x.lk && x.start >= start - 1e-6) { x.start += inserted; x.end += inserted; }
  S.P.clips.splice(sg.i, 0, leadClip, ill);
  const freezeAt = start + lead;
  if (sc) S.P.music.push({ id: uid(), media: sc.id, start: Math.max(0, freezeAt - 0.15), in: 0, out: sc.duration, volume: 1, fade_in: 0, fade_out: 0, fun: true });
  S.P.music.push({ id: uid(), media: voice.id, start: freezeAt + 0.45, in: 0, out: voice.duration, volume: 1.3, fade_in: 0, fade_out: 0, fun: true });
  if ($("#funBanner").checked) {
    const back = freezeAt + hold;  // la vidéo repart du début : « Quelques heures plus tôt… »
    S.P.texts.push({ id: uid(), text: $("#funTitle").value.trim() || G.title, start: back + 0.1, end: back + 2.4, size: 7, x: 0.5, y: 0.88, color: "#ffffff", box: true, auto: "fun" });
  }
  changed();
  for (const x of [...S.P.music, ...S.P.texts]) if ((x.fun || x.auto === "fun") && !x.lk) relink(x);
  S.sel = { type: "clip", id: ill.id };
  changed();
  seek(start);
  toast(`${G.done} : appuie sur Espace pour le regarder`);
}
/* « À suivre… » : la vidéo se fige à la tête de lecture, la suite est retirée. */
function applyASuivre(d) {
  const sg = segments().find((x) => x.c.id === funFor);
  if (!sg) return;
  const G = GENRES.asuivre;
  checkpoint();
  const [amb] = addMedia(d.ambiance ? [d.ambiance] : []);
  const t = clamp(S.t, sg.start + 0.2, sg.start + sg.len - 0.05);
  const ts = toLocal(sg, t);
  const hold = 4.5;
  const removed = sg.start + sg.len - t;
  for (const mu of S.P.music) if (!mu.lk && (mu.start || 0) >= t) mu.start = (mu.start || 0) + hold - removed;
  for (const x of S.P.texts) if (!x.lk && x.start >= t) { x.start += hold - removed; x.end += hold - removed; }
  sg.c.out = ts;
  const ill = { id: uid(), media: sg.c.media, in: Math.max(0, ts - 0.04), freeze: true, hold, fit: sg.c.fit, fun: true };
  if (sg.c.blur) ill.blur = JSON.parse(JSON.stringify(sg.c.blur));
  if ($("#funEffect").checked) ill.fx = G.fx;
  S.P.clips.splice(sg.i + 1, 0, ill);
  // La musique démarre juste avant l'arrêt sur image, comme dans le mème.
  if (amb) S.P.music.push({ id: uid(), media: amb.id, start: Math.max(0, t - 1.2), in: 0, out: amb.duration, volume: 0.9, fade_in: 0, fade_out: 0.8, fun: true });
  const ban = funBanner(G, t, t + hold);
  if (ban) S.P.texts.push(ban);
  changed();
  for (const x of [...S.P.texts]) if (x.auto === "fun" && !x.lk) relink(x);
  S.sel = { type: "clip", id: ill.id };
  changed();
  seek(Math.max(0, t - 1.5));
  toast(`${G.done} : appuie sur Espace pour le regarder`);
}

/* ---------- Superpositions : éléments visuels posés par-dessus, fond retirable ---------- */
const ovEls = new Map();      // id -> élément <video>/<img> de l'aperçu
const detourState = {};       // « media:clé » -> true (prêt) | "wait" | { progress, text } | "erreur"
function newOverlay(m, start) {
  const o = { id: uid(), media: m.id, start, in: 0, out: m.kind === "image" ? IMAGE_LEN : m.duration,
    x: 0.5, y: 0.5, scale: 0.4, opacity: 1, volume: 1, fade_in: 0, fade_out: 0, bg: { mode: "aucun" } };
  return o;
}
function bgKey(bg) {
  if (!bg || !bg.mode || bg.mode === "aucun") return "";
  if (bg.mode === "ia") return "ia";
  // même calcul que detour.key_of (le serveur renvoie la clé exacte quand il prépare l'aperçu)
  return bg._key || "";
}
async function requestDetour(o) {
  const m = M(o.media);
  if (!o.bg || o.bg.mode === "aucun") return;
  const r = await api.detour_request(m.id, o.bg);
  if (!r) return;
  o.bg._key = r.key;
  const k = m.id + ":" + r.key;
  if (r.ready) detourState[k] = true; else if (detourState[k] !== true) detourState[k] = detourState[k] || "wait";
  renderOverlays(); renderInspector();
}
function onDetour(d) {
  const k = d.media + ":" + d.key;
  if (d.state === "progress") detourState[k] = { progress: d.progress, text: d.text };
  else if (d.state === "done") { detourState[k] = true; for (const [id, e] of ovEls) if (e.dataset.media === d.media) { e.remove(); ovEls.delete(id); } }
  else if (d.state === "error") { detourState[k] = "erreur"; toast("Retrait du fond impossible : " + d.message, true); }
  renderOverlays();
  const it = findSel();
  if (S.sel?.type === "overlay" && it && it.media === d.media) {
    const st = $("#inspector .ov-status");
    if (st) st.textContent = detourLabel(it); else renderInspector();
  }
}
function detourLabel(o) {
  if (!o.bg || o.bg.mode === "aucun") return "";
  const st = detourState[o.media + ":" + bgKey(o.bg)];
  if (st === true) return "✓ Fond retiré (aperçu prêt)";
  if (st === "erreur") return "Retrait du fond impossible";
  if (st && st.text) return st.text;
  return "Préparation du retrait du fond…";
}
function ovSrc(o, m) {
  const key = bgKey(o.bg);
  if (key) return detourState[m.id + ":" + key] === true ? `${S.base}/d/${m.id}.${key}` : null;
  return m.kind === "image" ? mediaUrl(m, "i") : playableSrc(m);
}
function ovRect(o, m) {
  const st = $("#stage"), SW = st.clientWidth, SH = st.clientHeight;
  const [dw, dh] = m.width ? dims(o, m) : [16, 9];
  const w = (o.scale ?? 0.4) * SW, h = w * dh / dw;
  return { x: (o.x ?? 0.5) * SW - w / 2, y: (o.y ?? 0.5) * SH - h / 2, w, h };
}
function renderOverlays() {
  const layer = $("#ovLayer");
  const want = new Set();
  for (const o of S.P.overlays || []) {
    if (o.off) continue;
    const m = M(o.media), len = clipLen(o), off = S.t - (o.start || 0);
    const selected = S.sel?.id === o.id && !S.playing;
    if (!m || !((off >= 0 && off < len) || (selected && S.sel.type === "overlay"))) continue;
    const src = ovSrc(o, m);
    if (!src) continue;  // fond en cours de retrait : l'aperçu arrive dès qu'il est prêt
    want.add(o.id);
    let box = ovEls.get(o.id);
    if (!box || box.dataset.src !== src) {
      if (box) box.remove();
      box = el("div", "ov");
      box.dataset.id = o.id; box.dataset.src = src; box.dataset.media = m.id;
      const v = el(m.kind === "image" ? "img" : "video");
      v.src = src; if (v.tagName === "VIDEO") { v.preload = "auto"; v.playsInline = true; }
      box.appendChild(v);
      box.appendChild(el("div", "grip"));
      layer.appendChild(box);
      ovEls.set(o.id, box);
    }
    // l'ordre des éléments de la liste = l'ordre d'empilement (le dernier est devant)
    layer.appendChild(box);
    const r = ovRect(o, m);
    Object.assign(box.style, { left: r.x + "px", top: r.y + "px", width: r.w + "px", height: r.h + "px" });
    const cr = cropOf(o), med = box.firstChild;  // recadrage : image agrandie, seule la partie gardée est visible
    Object.assign(med.style, cr ? { position: "absolute", width: 100 / cr.w + "%", height: 100 / cr.h + "%",
      left: -cr.x / cr.w * 100 + "%", top: -cr.y / cr.h * 100 + "%",
      clipPath: `inset(${cr.y * 100}% ${(1 - cr.x - cr.w) * 100}% ${(1 - cr.y - cr.h) * 100}% ${cr.x * 100}%)` }
      : { position: "", width: "", height: "", left: "", top: "", clipPath: "" });
    box.classList.toggle("sel", S.sel?.id === o.id);
    let a = clamp(o.opacity ?? 1, 0, 1);
    const fi = Math.min(o.fade_in || 0, len / 2), fo = Math.min(o.fade_out || 0, len / 2);
    if (fi > 0 && off < fi) a *= clamp(off / fi, 0, 1);
    if (fo > 0 && off > len - fo) a *= clamp((len - off) / fo, 0, 1);
    box.style.opacity = off >= 0 && off < len ? a : a * 0.45;
  }
  for (const [id, box] of ovEls) if (!want.has(id)) { const v = box.firstChild; if (v.pause) v.pause(); box.remove(); ovEls.delete(id); }
}
function syncOverlays(playing) {
  for (const o of S.P.overlays || []) {
    const box = ovEls.get(o.id);
    const v = box && box.firstChild;
    if (!v || v.tagName !== "VIDEO") continue;
    const off = S.t - (o.start || 0), inside = off >= 0 && off < clipLen(o);
    v.muted = !!o.mute;
    v.volume = clamp((o.volume ?? 1) * trackVol("music"), 0, 1);
    const target = (o.in || 0) + Math.max(0, off);
    if (Math.abs(v.currentTime - target) > (playing ? 0.3 : 0.05)) try { v.currentTime = target; } catch (_) { /* */ }
    if (playing && inside) { if (v.paused) v.play().catch(() => {}); } else if (!v.paused) v.pause();
  }
}
/* Déplacer et redimensionner une superposition à la souris, dans l'aperçu. */
$("#ovLayer").addEventListener("pointerdown", (e) => {
  const box = e.target.closest(".ov");
  if (!box || e.button !== 0) return;
  e.stopPropagation(); e.preventDefault();
  const o = (S.P.overlays || []).find((x) => x.id === box.dataset.id);
  if (!o) return;
  if (S.playing) pause();
  S.sel = { type: "overlay", id: o.id };
  const st = $("#stage").getBoundingClientRect(), resize = e.target.classList.contains("grip");
  const o0 = { x: o.x ?? 0.5, y: o.y ?? 0.5, scale: o.scale ?? 0.4 }, x0 = e.clientX, y0 = e.clientY;
  let moved = false;
  const mv = (ev) => {
    if (!moved) { checkpoint(); moved = true; }
    if (resize) {
      const m = M(o.media), r = ovRect({ ...o, ...o0 }, m);
      o.scale = clamp(o0.scale * (r.w + (ev.clientX - x0) * 2) / r.w, 0.03, 3);
    } else {
      o.x = clamp(o0.x + (ev.clientX - x0) / st.width, -0.5, 1.5);
      o.y = clamp(o0.y + (ev.clientY - y0) / st.height, -0.5, 1.5);
    }
    renderOverlays(); renderInspector();
  };
  const up = () => { window.removeEventListener("pointermove", mv); window.removeEventListener("pointerup", up); if (moved) changed(); else renderAll(); };
  window.addEventListener("pointermove", mv);
  window.addEventListener("pointerup", up);
});
function renderOverlayInspector(box, o) {
  const m = M(o.media);
  box.appendChild(el("h3", "", "Superposition"));
  box.appendChild(el("div", "sub", esc(m.name) + " · glisse-la dans l'aperçu, poignée jaune pour la taille"));
  const pos = el("div", "chips");
  for (const [n, x, y] of [["↖", 0.2, 0.2], ["↑", 0.5, 0.2], ["↗", 0.8, 0.2], ["←", 0.2, 0.5], ["●", 0.5, 0.5], ["→", 0.8, 0.5], ["↙", 0.2, 0.8], ["↓", 0.5, 0.8], ["↘", 0.8, 0.8]]) {
    const b = btn(n, () => { checkpoint(); o.x = x; o.y = y; changed(); }, "Placer ici");
    if (Math.abs((o.x ?? 0.5) - x) < 0.02 && Math.abs((o.y ?? 0.5) - y) < 0.02) b.classList.add("on");
    pos.appendChild(b);
  }
  box.appendChild(field("Position", pos));
  box.appendChild(slider("Taille", 0.05, 1.5, 0.01, () => o.scale ?? 0.4, (v) => { o.scale = v; }, (v) => Math.round(v * 100) + " % de la largeur"));
  if (m.width) cropField(box, o, m);
  box.appendChild(slider("Opacité", 0, 1, 0.05, () => o.opacity ?? 1, (v) => { o.opacity = v; }, (v) => Math.round(v * 100) + " %"));
  // Fond : garder, retirer une couleur unie, ou retirer par IA.
  const bg = o.bg || (o.bg = { mode: "aucun" });
  const chips = el("div", "chips");
  for (const [v, n, t] of [["aucun", "Garder", "Garder l'image entière (la transparence d'un PNG est conservée)"], ["couleur", "Couleur unie", "Rendre transparent un fond uni : fond vert, mur blanc…"], ["ia", "Retirer (IA)", "Détourer automatiquement la personne ou l'objet principal"]]) {
    const b = btn(n, async () => {
      checkpoint();
      bg.mode = v; delete bg._key;
      if (v === "couleur" && !bg.color) bg.color = await api.detour_pick_color(m.id);
      changed(); requestDetour(o);
    }, t);
    if ((bg.mode || "aucun") === v) b.classList.add("on");
    chips.appendChild(b);
  }
  box.appendChild(field("Fond", chips));
  if (bg.mode === "couleur") {
    const r = el("div", "row");
    const c = el("input"); c.type = "color"; c.value = bg.color || "#00ff00";
    c.onchange = () => { checkpoint(); bg.color = c.value; delete bg._key; changed(); requestDetour(o); };
    r.appendChild(c);
    r.appendChild(btn("🎯 Pipette auto", async () => { checkpoint(); bg.color = await api.detour_pick_color(m.id); delete bg._key; changed(); requestDetour(o); }, "Prendre la couleur des bords de l'image"));
    box.appendChild(field("Couleur à retirer", r));
    const sl = (label, key, min, max, def) => {
      const f = slider(label, min, max, 0.01, () => bg[key] ?? def, (v) => { bg[key] = v; delete bg._key; }, (v) => Math.round(v * 100) + " %");
      f.querySelector("input").addEventListener("change", () => requestDetour(o));
      return f;
    };
    box.appendChild(sl("Tolérance", "sim", 0.02, 0.8, 0.25));
    box.appendChild(sl("Adoucissement des bords", "blend", 0, 0.5, 0.08));
  }
  if (bg.mode !== "aucun") {
    box.appendChild(el("div", "ov-status", esc(detourLabel(o))));
    if (!bgKey(bg)) requestDetour(o);
  }
  if (m.kind === "image") {
    box.appendChild(slider("Durée", 0.5, 60, 0.5, () => clipLen(o), (v) => { o.in = 0; o.out = v; }, (v) => v.toFixed(1) + " s"));
  }
  if (m.has_audio) {
    box.appendChild(slider("Volume", 0, 2, 0.05, () => o.volume ?? 1, (v) => { o.volume = v; }, (v) => Math.round(v * 100) + " %"));
    const ck = el("label", "check", `<input type="checkbox" ${o.mute ? "checked" : ""}> Couper le son`);
    ck.querySelector("input").onchange = (e) => { checkpoint(); o.mute = e.target.checked; changed(); };
    box.appendChild(el("div", "field")).appendChild(ck);
  }
  const len = clipLen(o);
  box.appendChild(slider("Apparition en fondu", 0, Math.min(5, len / 2), 0.1, () => o.fade_in || 0, (v) => { o.fade_in = v; }, (v) => v.toFixed(1) + " s"));
  box.appendChild(slider("Disparition en fondu", 0, Math.min(5, len / 2), 0.1, () => o.fade_out || 0, (v) => { o.fade_out = v; }, (v) => v.toFixed(1) + " s"));
  const order = el("div", "row");
  const i = S.P.overlays.indexOf(o);
  const toFront = btn("⬆ Devant", () => { checkpoint(); S.P.overlays.splice(i, 1); S.P.overlays.push(o); changed(); }, "Mettre au premier plan");
  const toBack = btn("⬇ Derrière", () => { checkpoint(); S.P.overlays.splice(i, 1); S.P.overlays.unshift(o); changed(); }, "Mettre derrière les autres superpositions");
  toFront.disabled = i === S.P.overlays.length - 1; toBack.disabled = i === 0;
  order.append(toBack, toFront);
  box.appendChild(field("Empilement", order));
  const nav = el("div", "row");
  nav.appendChild(btn("⇤ Aller au début", () => goItem("start")));
  nav.appendChild(btn("Aller à la fin ⇥", () => goItem("end")));
  box.appendChild(field("Tête de lecture", nav));
  const acts = el("div", "row");
  acts.appendChild(btn("⧉ Dupliquer", duplicateSel));
  acts.appendChild(btn("🗑 Supprimer", deleteSel));
  box.appendChild(acts);
}

/* ---------- Aperçu ---------- */
const V = [$("#vA"), $("#vB")];
let cur = 0;                 // élément vidéo affiché
let shownSeg = -1;
let wallLast = 0;
const audios = new Map();    // id musique -> <audio>

function stageSize() {
  if (S.P.canvas && S.P.canvas.w > 0 && S.P.canvas.h > 0) return [S.P.canvas.w, S.P.canvas.h];
  const segs = segments();
  const first = segs.find((s) => s.m && s.m.width && s.m.height);
  return first ? dims(first.c, first.m) : [16, 9];
}
function layoutStage() {
  const area = $("#previewArea");
  const [w, h] = stageSize();
  const aw = area.clientWidth - 20, ah = area.clientHeight - 20 - 40;
  const k = Math.min(aw / w, ah / h);
  const st = $("#stage");
  st.style.width = Math.max(80, Math.floor(w * k)) + "px";
  st.style.height = Math.max(45, Math.floor(h * k)) + "px";
  st.style.flex = "none";
  if (S.P && !S.playing) showFrame(S.t, false); else renderTexts();  // recadrage : positions en pixels
}
function segAt(t) {
  const segs = segments();
  for (const s of segs) if (t < s.start + s.len - 1e-6) return s;
  return null;
}
function playableSrc(m) {
  if (!m || m.missing) return null;
  if (m.needs_proxy && !m.proxy_ready) return null;
  return mediaUrl(m) + (m.proxy_ready ? "?p=1" : "");
}
/* Affiche l'image du montage à l'instant t (sans lancer la lecture). */
function showFrame(t, forceSeek = true) {
  const seg = segAt(t);
  const msg = $("#stageMsg");
  const still = $("#still");
  msg.textContent = "";
  if (!seg) {
    V.forEach((v) => { v.classList.remove("show"); if (!v.paused) v.pause(); });
    still.classList.remove("show");
    shownSeg = -1;
    if (!S.P.clips.length) msg.innerHTML = S.P.media.length
      ? "Double-clique sur un média (ou glisse-le dans la frise) pour l'ajouter au montage"
      : "Importe des vidéos, des photos ou de la musique pour commencer";
    renderTexts(); return;
  }
  const { c, m } = seg;
  if (m.kind === "image") {
    V.forEach((v) => { v.classList.remove("show"); if (!v.paused) v.pause(); });
    const src = mediaUrl(m, "i");
    if (still.dataset.src !== src) { still.src = src; still.dataset.src = src; }
    still.classList.add("show");
    still.style.objectFit = FIT_CSS[c.fit] || "contain";
    applyFade(still, seg, t - seg.start);
  } else {
    still.classList.remove("show");
    const src = playableSrc(m);
    if (!src) {
      V.forEach((v) => v.classList.remove("show"));
      msg.textContent = m.missing ? "Fichier introuvable" : "Préparation de l'aperçu de ce format…";
    } else {
      let v = V[cur];
      if (v.dataset.src !== src) {
        const other = V[1 - cur];
        if (other.dataset.src === src) { cur = 1 - cur; v = other; }
        else { v.src = src; v.dataset.src = src; }
      }
      const target = c.freeze ? (c.in || 0) : (c.in || 0) + (t - seg.start) * (c.speed || 1);
      if (c.freeze && !v.paused) v.pause();
      if (forceSeek || Math.abs(v.currentTime - target) > 0.3) {
        try { v.currentTime = target; } catch (_) { /* pas encore chargé */ }
      }
      v.playbackRate = c.speed || 1;
      v.muted = !!c.mute || !!(c.voice && m.has_audio);
      v.volume = clamp((c.volume ?? 1) * trackVol("video"), 0, 1);
      v.style.objectFit = FIT_CSS[c.fit] || "contain";
      V[1 - cur].classList.remove("show");
      if (!V[1 - cur].paused) V[1 - cur].pause();
      v.classList.add("show");
      applyFade(v, seg, t - seg.start);
    }
  }
  if (shownSeg !== seg.i) { shownSeg = seg.i; preloadNext(seg); }
  renderTexts();
}
const FX_CSS = {  // mêmes effets qu'à l'export (export.FX)
  sordide: ["grayscale(.88) contrast(1.25) brightness(.85)", 0.12, "vignette"],
  docu: ["saturate(1.18) sepia(.12)", 0.08, ""],
  trailer: ["contrast(1.22) saturate(.8) brightness(.97)", 0.10, "letterbox"],
  pub: ["saturate(1.55) contrast(1.1) brightness(1.04)", 0.06, ""],
  asuivre: ["sepia(1) contrast(1.05)", 0, "vignette"],
  scratch: ["saturate(.8) contrast(1.08)", 0.05, ""],
};
function applyFade(node, seg, off) {
  const fi = Math.min(seg.c.fade_in || 0, seg.len / 2), fo = Math.min(seg.c.fade_out || 0, seg.len / 2);
  let k = 1;
  if (fi > 0 && off < fi) k = off / fi;
  if (fo > 0 && off > seg.len - fo) k = Math.min(k, (seg.len - off) / fo);
  node.style.opacity = clamp(k, 0, 1);
  // « Suivre le visage » : la partie visible de l'image suit le visage principal.
  if (placeCropped(node, seg.c, seg.m)) {
    /* recadré : position calculée par placeCropped */
  } else if (seg.c.fit === "suivre" && seg.c.follow && seg.m.width) {
    const ts = isStill(seg) ? (seg.c.in || 0) : (seg.c.in || 0) + off * (seg.c.speed || 1);
    const [px, py] = followOffset(seg.c, seg.m, ts);
    node.style.objectPosition = `${(px * 100).toFixed(2)}% ${(py * 100).toFixed(2)}%`;
  } else node.style.objectPosition = "";
  // Le flou des visages apparaît et disparaît avec le fondu de l'image.
  $("#blurLayer").style.opacity = node.style.opacity;
  // Effets du mode fun : couleurs, zoom lent, habillage (vignette, bandes cinémascope).
  const fx = FX_CSS[seg.c.fx];
  node.style.filter = fx ? fx[0] : "";
  node.style.transform = fx && fx[1] ? `scale(${1 + fx[1] * clamp(off / seg.len, 0, 1)})` : "";
  $("#blurLayer").style.transform = node.style.transform;  // le flou suit le zoom lent
  $("#stage").classList.toggle("vignette", !!fx && fx[2] === "vignette");
  $("#stage").classList.toggle("letterbox", !!fx && fx[2] === "letterbox");
}
function preloadNext(seg) {
  const next = segments()[seg.i + 1];
  if (!next || next.m.kind === "image") return;
  const src = playableSrc(next.m);
  const o = V[1 - cur];
  if (!src || o === V[cur] || o.dataset.src === src && Math.abs(o.currentTime - (next.c.in || 0)) < 0.05) return;
  if (o.dataset.src !== src) { o.src = src; o.dataset.src = src; }
  try { o.currentTime = next.c.in || 0; } catch (_) { /* */ }
}
function syncMusic(playing) {
  syncOverlays(playing);
  const ids = new Set(S.P.music.map((x) => x.id));
  for (const [id, a] of audios) if (!id.startsWith("v:") && !ids.has(id)) { a.pause(); audios.delete(id); }
  syncVoices(playing);
  for (const mu of S.P.music) {
    const m = M(mu.media);
    if (mu.off) { const a0 = audios.get(mu.id); if (a0 && !a0.paused) a0.pause(); continue; }
    let src = playableSrc(m);
    if (src && mu.voice) src = voiceSrc(m, mu.voice);
    if (!src) { const a0 = audios.get(mu.id); if (a0 && !a0.paused) a0.pause(); continue; }
    let a = audios.get(mu.id);
    if (!a) { a = new Audio(); a.preload = "auto"; audios.set(mu.id, a); }
    if (a.dataset.src !== src) { a.src = src; a.dataset.src = src; }
    const len = clipLen(mu), off = S.t - (mu.start || 0);
    const inside = off >= 0 && off < len;
    let vol = mu.mute ? 0 : clamp((mu.volume ?? 1) * trackVol("music"), 0, 1);
    const fi = mu.fade_in || 0, fo = mu.fade_out || 0;
    if (inside && fi > 0 && off < fi) vol *= off / fi;
    if (inside && fo > 0 && off > len - fo) vol *= (len - off) / fo;
    a.volume = clamp(vol, 0, 1);
    if (playing && inside) {
      const target = (mu.in || 0) + off;
      if (Math.abs(a.currentTime - target) > 0.25) try { a.currentTime = target; } catch (_) { /* */ }
      if (a.paused) a.play().catch(() => {});
    } else if (!a.paused) a.pause();
  }
}
function play() {
  if (S.playing) return pause();
  if (totalLen() <= 0) return;
  if (S.t >= totalLen() - 0.02) S.t = 0;
  S.playing = true;
  $("#bPlay").textContent = "❚❚";
  showFrame(S.t, true);
  const seg = segAt(S.t);
  if (seg && seg.m.kind === "video" && !seg.c.freeze && playableSrc(seg.m)) V[cur].play().catch(() => {});
  wallLast = performance.now();
  requestAnimationFrame(tick);
}
function pause() {
  S.playing = false;
  $("#bPlay").textContent = "▶";
  V.forEach((v) => v.pause());
  syncMusic(false);
  updatePlayhead();
}
function tick(now) {
  if (!S.playing) return;
  const dt = (now - wallLast) / 1000;
  wallLast = now;
  const seg = segAt(S.t);
  const v = V[cur];
  if (seg && seg.m.kind === "video" && playableSrc(seg.m) && v.dataset.src === playableSrc(seg.m) && !v.paused && v.readyState >= 2) {
    const t = seg.start + (v.currentTime - (seg.c.in || 0)) / (seg.c.speed || 1);
    S.t = clamp(t, seg.start, seg.start + seg.len);
    if (S.t >= seg.start + seg.len - 0.03 || v.ended) S.t = seg.start + seg.len;
  } else if (seg && seg.m.kind === "video" && playableSrc(seg.m) && v.paused === false) {
    // la vidéo se charge : on attend sans avancer
  } else {
    S.t += dt;
  }
  const total = totalLen();
  if (S.t >= total) { S.t = total; pause(); showFrame(S.t); return; }
  const nseg = segAt(S.t);
  if (nseg !== null && (!seg || nseg.i !== seg.i)) {
    showFrame(S.t, true);
    if (nseg.m.kind === "video" && !nseg.c.freeze && playableSrc(nseg.m)) V[cur].play().catch(() => {});
  } else if (nseg) {
    if (nseg.m.kind === "image") applyFade($("#still"), nseg, S.t - nseg.start);
    else applyFade(V[cur], nseg, S.t - nseg.start);
    if (nseg.m.kind === "video" && !nseg.c.freeze && V[cur].paused && playableSrc(nseg.m)) V[cur].play().catch(() => {});
  } else if (seg) {
    showFrame(S.t, true); // fin de la piste principale : écran noir, la musique continue
  }
  syncMusic(true);
  renderTexts();
  updatePlayhead();
  requestAnimationFrame(tick);
}
function seek(t) {
  S.t = clamp(t, 0, Math.max(totalLen(), textEnd()));
  if (S.playing) {
    const seg = segAt(S.t);
    showFrame(S.t, true);
    if (seg && seg.m.kind === "video" && !seg.c.freeze) V[cur].play().catch(() => {});
    syncMusic(true);
  } else showFrame(S.t, true);
  updatePlayhead(true);
}
// --- Effet caméscope (tout le montage ; même rendu qu'export.cam_*) -----------------------------
const MOIS = ["JANV", "FÉVR", "MARS", "AVR", "MAI", "JUIN", "JUIL", "AOÛT", "SEPT", "OCT", "NOV", "DÉC"];
const pad2 = (n) => String(n).padStart(2, "0");
function camDefaults() {
  const d = new Date();
  return { on: true, usure: 0.5, rec: true, date: true, son: true,
    jour: `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`, heure: `${pad2(d.getHours())}:${pad2(d.getMinutes())}` };
}
function openCam() {
  const c = S.P.cam || camDefaults();
  $("#camOn").checked = !!(S.P.cam ? S.P.cam.on : true);
  $("#camUsure").value = Math.round((c.usure ?? 0.5) * 100);
  $("#camRec").checked = c.rec !== false; $("#camDate").checked = c.date !== false; $("#camSon").checked = c.son !== false;
  $("#camJour").value = c.jour || camDefaults().jour; $("#camHeure").value = c.heure || camDefaults().heure;
  $("#camDlg").hidden = false;
  if (!S.P.cam) camFromDialog();  // ouvrir la fenêtre allume l'effet : on voit tout de suite le résultat
}
function camFromDialog(e) {
  checkpoint(e && e.target.id === "camUsure" ? "camUsure" : "cam");
  S.P.cam = { on: $("#camOn").checked, usure: +$("#camUsure").value / 100, rec: $("#camRec").checked,
    date: $("#camDate").checked, son: $("#camSon").checked, jour: $("#camJour").value, heure: $("#camHeure").value };
  $("#camUsure").disabled = $("#camRec").disabled = $("#camDate").disabled = $("#camSon").disabled = !S.P.cam.on;
  $("#camJour").disabled = $("#camHeure").disabled = !S.P.cam.on || !S.P.cam.date;
  softChange();
  $("#bCam").classList.toggle("on", S.P.cam.on);
}
function renderCam() {
  const c = S.P.cam && S.P.cam.on ? S.P.cam : null;
  const st = $("#stage"), lay = $("#camLayer");
  st.classList.toggle("cam", !!c);
  $("#bCam").classList.toggle("on", !!c);
  if (!c) return;
  const u = c.usure ?? 0.5;
  st.style.setProperty("--cam-blur", (st.clientWidth / 1280 * (0.4 + 1.1 * u)).toFixed(2) + "px");
  st.style.setProperty("--cam-line", (0.06 + 0.10 * u).toFixed(2));
  st.style.setProperty("--cam-grain", (0.10 + 0.25 * u).toFixed(2));
  lay.classList.toggle("no-rec", c.rec === false);
  lay.classList.toggle("no-date", c.date === false);
  lay.querySelector(".cam-rec i").classList.toggle("off", (S.t % 1) >= 0.6);
  let d = new Date(c.jour + "T00:00:00");
  if (isNaN(d)) d = new Date();
  lay.querySelector(".cam-d").textContent = `${d.getDate()} ${MOIS[d.getMonth()]} ${d.getFullYear()}`;
  const [h, m] = (c.heure || "").split(":").map(Number);
  const now = new Date();
  const sec = ((isNaN(h) ? now.getHours() : h) * 3600 + (isNaN(m) ? now.getMinutes() : m) * 60 + Math.floor(S.t)) % 86400;
  lay.querySelector(".cam-h").textContent = `${pad2(Math.floor(sec / 3600))}:${pad2(Math.floor(sec / 60) % 60)}:${pad2(sec % 60)}`;
}
function renderTexts() {
  renderBlur();
  renderCam();
  renderOverlays();
  const layer = $("#textLayer");
  layer.innerHTML = "";
  const st = $("#stage"), H = st.clientHeight, W = st.clientWidth;
  for (const x of S.P.texts) {
    if (!(S.t >= x.start && S.t < x.end) && !(S.sel?.id === x.id && !S.playing)) continue;
    if (!String(x.text || "").trim() || x.off) continue;
    if (x.kind === "bandeau") { layer.appendChild(bandeauEl(x, W, H)); continue; }
    const boxed = x.box !== false;
    const d = el("div", "tx " + (boxed ? "box" : "stroke") + (S.sel?.id === x.id ? " sel" : ""));
    // Même règle qu'à l'export : coupé en lignes pour tenir dans l'image, réduit si besoin.
    const fit = fitText(String(x.text), H * (x.size || 8) / 100, W, H, boxed);
    const toks = fit.text.split("\n").map((l) => l.split(" "));
    if (x.hl && x.words && toks.flat().length === x.words.length) {
      // Sous-titre animé : le mot prononcé prend la couleur choisie.
      let n = 0;
      d.innerHTML = toks.map((line) => line.map((tok) => {
        const w = x.words[n++], on = S.t >= x.start + w.s && S.t < Math.min(x.end, x.start + w.e);
        return `<span${on ? ` style="color:${esc(x.hl)}"` : ""}>${esc(tok)}</span>`;
      }).join(" ")).join("\n");
    } else d.textContent = fit.text;
    d.style.fontSize = fit.size + "px";
    d.style.color = x.color || "#ffffff";
    const pad = textPad(fit.size, boxed);
    if (boxed) d.style.boxShadow = `0 0 0 ${pad}px rgba(0,0,0,.45)`;
    if (!(S.t >= x.start && S.t < x.end)) d.style.opacity = 0.45;
    layer.appendChild(d);
    const xx = x.x ?? 0.5, yy = x.y ?? 0.85;
    d.style.left = pad + (W - d.offsetWidth - 2 * pad) * xx + "px";
    d.style.top = pad + (H - d.offsetHeight - 2 * pad) * yy + "px";
  }
}
const BANDEAUX = {  // mêmes couleurs qu'à l'export (export.BANDEAUX)
  jt: ["rgba(255,255,255,.96)", "#111", "#d7141a", "#d7141a", "#fff"],
  docu: ["rgba(0,0,0,.55)", "#fff", "#8cc63f", "#5e8d2b", "#fff"],
  pub: ["#ffd400", "#111", "#e4002b", "#e4002b", "#fff"],
  asuivre: ["rgba(59,42,20,.88)", "#f3e3c3", "#f3e3c3", "#3b2a14", "#f3e3c3"],
};
/* Bandeau JT : même mise en page qu'à l'export (export.bandeau_layout). */
function bandeauEl(x, W, H) {
  const s = Math.min(H / 720, W / 1280 * 1.4);
  const tSize0 = Math.max(10, Math.round(34 * s)), kSize = Math.max(8, Math.round(22 * s));
  const padX = Math.round(22 * s), padY = Math.round(12 * s), kPadX = Math.round(14 * s), kPadY = Math.round(7 * s);
  const stripe = Math.max(3, Math.round(8 * s)), left = Math.round(W * 0.05);
  const maxTextW = W * 0.9 - stripe - 2 * padX;
  const fit = fitText(String(x.text).toUpperCase(), tSize0, Math.floor(maxTextW / TEXT_MAX_W) + 1, H, false);
  const lines = fit.text.split("\n");
  const textW = Math.max(...lines.map((l) => textWidth(l, fit.size)));
  const tH = Math.round(lines.length * fit.size * 1.18 + 2 * padY), tW = Math.round(stripe + 2 * padX + textW);
  const tTop = Math.round(H * 0.9) - tH;
  const d = el("div", "bandeau" + (S.sel?.id === x.id ? " sel" : "") + (S.t >= x.start && S.t < x.end ? "" : " dim"));
  const [barBg, ink, stripeC, kBg, kInk] = BANDEAUX[x.style] || BANDEAUX.jt;
  Object.assign(d.style, { left: 0, top: 0, width: W + "px", height: H + "px" });
  const bar = el("div", "bar");
  bar.textContent = fit.text;
  Object.assign(bar.style, { left: left + "px", top: tTop + "px", width: tW + "px", height: tH + "px", fontSize: fit.size + "px",
    padding: `${padY}px ${padX}px ${padY}px ${stripe + padX}px`, boxSizing: "border-box" });
  bar.style.setProperty("--stripe", stripe + "px");
  bar.style.setProperty("--stripe-c", stripeC);
  Object.assign(bar.style, { background: barBg, color: ink });
  d.appendChild(bar);
  const kick = String(x.kicker || "").trim().toUpperCase();
  if (kick) {
    const kH = Math.round(kSize * 1.2 + 2 * kPadY);
    const k = el("div", "kick");
    k.textContent = kick;
    Object.assign(k.style, { background: kBg, color: kInk });
    Object.assign(k.style, { left: left + "px", top: tTop - kH + "px", height: kH + "px", fontSize: kSize + "px",
      padding: `${kPadY}px ${kPadX}px`, boxSizing: "border-box" });
    d.appendChild(k);
  }
  return d;
}
const TEXT_MAX_W = 0.92, TEXT_MAX_H = 0.85;
const textPad = (size, boxed) => (boxed ? Math.max(4, size / 4) : Math.max(1, size / 18));
const measureCtx = document.createElement("canvas").getContext("2d");
function textWidth(t, size) {
  measureCtx.font = `700 ${size}px ${S.android ? '"Clap Texte"' : '"Segoe UI"'}, sans-serif`;
  return measureCtx.measureText(t).width;
}
function wrapWords(text, size, maxW) {
  const out = [];
  for (const para of text.replace(/\r\n/g, "\n").split("\n")) {
    let cur = "";
    for (const w of para.split(" ")) {
      const cand = cur ? cur + " " + w : w;
      if (cur && textWidth(cand, size) > maxW) { out.push(cur); cur = w; } else cur = cand;
    }
    out.push(cur);
  }
  return out;
}
function fitText(text, size, W, H, boxed) {
  let lines = [];
  for (let n = 0; n < 40; n++) {
    const pad = textPad(size, boxed), maxW = W * TEXT_MAX_W - 2 * pad;
    lines = wrapWords(text, size, maxW);
    const widest = Math.max(0, ...lines.map((l) => textWidth(l, size)));
    const height = lines.length * size * 1.2 + 2 * pad;
    if ((widest <= maxW && height <= H * TEXT_MAX_H) || size <= 6) break;
    const k = Math.min(widest > maxW ? maxW / widest : 1, height > H * TEXT_MAX_H ? H * TEXT_MAX_H / height : 1);
    size = Math.max(6, Math.min(size - 0.5, size * k));
  }
  return { text: lines.join("\n"), size };
}

/* ---------- Frise ---------- */
const LANE = 40;
const WAVE_H = 24;  // hauteur de la forme d'onde sous les vignettes d'une vidéo
let showWaves = true;
try { showWaves = localStorage.getItem("clap.waves") !== "0"; } catch (_) { /* stockage indisponible */ }
const mainH = () => (showWaves && S.P.clips.some((c) => M(c.media)?.kind === "video") ? 62 + WAVE_H : 62);
function lanes(items, startOf, endOf) {
  const sorted = [...items].sort((a, b) => startOf(a) - startOf(b));
  const ends = [], lane = new Map();
  for (const it of sorted) {
    let k = ends.findIndex((e) => e <= startOf(it) + 1e-6);
    if (k < 0) { k = ends.length; ends.push(0); }
    ends[k] = endOf(it);
    lane.set(it.id, k);
  }
  return { lane, n: Math.max(1, ends.length) };
}
function tracksLayout() {
  const tl = lanes(S.P.texts.filter((x) => !x.off), (x) => x.start, (x) => x.end);
  const ol = lanes((S.P.overlays || []).filter((x) => !x.off), (x) => x.start || 0, (x) => (x.start || 0) + clipLen(x));
  const ml = lanes(S.P.music.filter((x) => !x.off), (x) => x.start || 0, (x) => (x.start || 0) + clipLen(x));
  const OL = 46, th = tl.n * LANE, oh = ol.n * OL;
  return {
    text: { y: 0, h: th, lanes: tl },
    overlay: { y: th, h: oh, lanes: ol, lane: OL },
    main: { y: th + oh, h: mainH() },
    music: { y: th + oh + mainH(), h: ml.n * LANE, lanes: ml },
  };
}
function renderTimeline() {
  syncLinks();
  const L = tracksLayout();
  const total = Math.max(totalLen(), textEnd());
  const scroll = $("#tlScroll");
  const width = Math.max(scroll.clientWidth, (total + 10) * S.pps);
  $("#tlInner").style.width = width + "px";

  // Étiquettes des pistes
  const labels = $("#tlLabels");
  labels.innerHTML = "";
  for (const [k, name, col] of [["text", "Textes", "var(--texte)"], ["overlay", "Superpositions", "var(--overlay)"], ["main", "Vidéo", "var(--video)"], ["music", "Son", "var(--audio)"]]) {
    // Sur téléphone, la colonne est étroite : nom court pour les superpositions.
    const shown = k === "overlay" && document.body.classList.contains("mobile") ? "Superpos." : name;
    const d = el("div", "lab", `<span class="tn"><i style="background:${col}"></i><b>${shown}</b></span>`);
    d.title = name;
    d.style.height = L[k].h + "px";
    const tk = { main: "video", music: "music" }[k];
    if (tk) {
      const t = (S.P.tracks || {})[tk] || {};
      const ctl = el("span", "tv");
      const mb = el("button", "tmute" + (t.mute ? " on" : ""), t.mute ? "🔇" : "🔊");
      mb.title = t.mute ? "Rétablir le son de la piste" : "Couper le son de toute la piste";
      mb.onclick = () => { setTrack(tk, { mute: !t.mute }); renderTimeline(); };
      const r = el("input");
      Object.assign(r, { type: "range", min: 0, max: 2, step: 0.05, value: t.volume ?? 1 });
      r.title = `Volume de la piste ${name} : ${Math.round((t.volume ?? 1) * 100)} %`;
      r.oninput = () => { setTrack(tk, { volume: +r.value }, "trk" + tk); r.title = `Volume de la piste ${name} : ${Math.round(r.value * 100)} %`; pct.textContent = Math.round(r.value * 100) + "%"; };
      r.onchange = () => renderTimeline();
      const pct = el("span", "pct", Math.round((t.volume ?? 1) * 100) + "%");
      ctl.append(mb, r, pct);
      d.appendChild(ctl);
      if (t.mute) d.classList.add("tmuted");
    }
    labels.appendChild(d);
  }

  // Règle
  const ruler = $("#ruler");
  ruler.innerHTML = "";
  const steps = [0.5, 1, 2, 5, 10, 15, 30, 60, 120, 300, 600];
  const step = steps.find((s) => s * S.pps >= 70) || 600;
  for (let t = 0; t * S.pps < width; t += step) {
    const d = el("div", "tick", fmt(t, step < 1 ? 1 : 0));
    d.style.left = t * S.pps + "px";
    ruler.appendChild(d);
    const half = el("div", "tick minor");
    half.style.left = (t + step / 2) * S.pps + "px";
    ruler.appendChild(half);
  }

  // Pistes
  const tracks = $("#tracks");
  tracks.innerHTML = "";
  const mk = (k) => { const d = el("div", "track " + k); d.dataset.track = k; d.style.height = L[k].h + "px"; tracks.appendChild(d); return d; };
  const tText = mk("text"), tOver = mk("overlay"), tMain = mk("main"), tMusic = mk("music");
  if (!(S.P.overlays || []).length) tOver.appendChild(el("div", "hint", document.body.classList.contains("mobile") ? "Superposer : bouton ▣ d'un média (fond retirable)" : "Glisse ici une vidéo ou une photo à superposer (fond retirable)"));
  for (const o of S.P.overlays || []) {
    if (o.off) continue;
    const m = M(o.media);
    const d = clipBox("overlay", o, o.start || 0, clipLen(o), m);
    d.classList.add("overlay-clip");
    d.style.top = L.overlay.lanes.lane.get(o.id) * L.overlay.lane + 3 + "px";
    d.style.height = L.overlay.lane - 6 + "px"; d.style.bottom = "auto";
    if (m.thumb) d.style.backgroundImage = `url(${mediaUrl(m, "t")})`;
    if (o.bg && o.bg.mode && o.bg.mode !== "aucun") d.appendChild(el("span", "anon-badge", o.bg.mode === "ia" ? "✂️" : "🟩"));
    if (o.lk) { d.classList.add("linked"); d.title = "Lié à la vidéo en dessous : il la suit quand elle bouge"; }
    tOver.appendChild(d);
  }
  if (!S.P.texts.length) tText.appendChild(el("div", "hint", "Bouton « T Texte » pour ajouter un titre"));
  const touch = document.body.classList.contains("mobile");
  if (!S.P.clips.length) tMain.appendChild(el("div", "hint", touch ? "Ajoute tes vidéos et photos avec « 🎞 Médias » (bouton +)" : "Glisse ici tes vidéos et photos"));
  if (!S.P.music.length) tMusic.appendChild(el("div", "hint", touch ? "Musique ou voix off : « 🎞 Médias », bouton + d'un son" : "Glisse ici une musique ou une voix off"));

  for (const s of segments()) {
    const d = clipBox("clip", s.c, s.start, s.len, s.m);
    d.classList.add(s.m.kind);
    if (s.m.thumb) d.style.backgroundImage = `url(${mediaUrl(s.m, "t")})`;
    if (s.c.speed && s.c.speed !== 1) d.appendChild(el("span", "spd", `×${s.c.speed}`));
    if (s.m.kind === "video" && (s.c.mute || !s.m.has_audio)) d.classList.add("muted");
    if (showWaves && s.m.kind === "video" && !s.c.freeze) d.appendChild(videoWave(s));
    if (s.c.freeze) d.appendChild(el("span", "anon-badge", "🎬"));
    if (s.c.blur || s.c.voice) d.appendChild(el("span", "anon-badge", (s.c.blur ? "🙈" : "") + (s.c.voice ? "🤖" : "")));
    tMain.appendChild(d);
  }
  for (const mu of S.P.music) {
    if (mu.off) continue;
    const m = M(mu.media);
    const d = clipBox("music", mu, mu.start || 0, clipLen(mu), m);
    d.classList.add("audio");
    d.style.top = L.music.lanes.lane.get(mu.id) * LANE + 3 + "px";
    d.style.height = LANE - 6 + "px"; d.style.bottom = "auto";
    if (m.wave) {
      d.style.backgroundImage = `url(${mediaUrl(m, "w")})`;
      d.style.backgroundSize = `${m.duration * S.pps}px 100%`;
      d.style.backgroundPosition = `${-(mu.in || 0) * S.pps}px 0`;
    }
    if (mu.mute) d.classList.add("muted");
    if (mu.lk) { d.classList.add("linked"); d.title = "Lié à la vidéo au-dessus : il la suit quand elle bouge"; }
    tMusic.appendChild(d);
  }
  for (const x of S.P.texts) {
    if (x.off) continue;  // moment coupé de sa vidéo : masqué
    const d = clipBox("text", x, x.start, x.end - x.start, null, x.text || "(texte vide)");
    if (x.lk) { d.classList.add("linked"); d.title = "Lié à la vidéo en dessous : il la suit quand elle bouge"; }
    d.classList.add("text");
    d.style.top = L.text.lanes.lane.get(x.id) * LANE + 3 + "px";
    d.style.height = LANE - 6 + "px"; d.style.bottom = "auto";
    tText.appendChild(d);
  }
  updatePlayhead();
}
/* Piste sonore d'une vidéo : la forme d'onde de l'extrait utilisé, sous les vignettes. */
function videoWave(s) {
  const { c, m } = s;
  const box = el("div", "vwave");
  box.style.height = WAVE_H + "px";
  if (!m.has_audio) { box.classList.add("none"); box.textContent = "pas de son"; return box; }
  if (!m.wave) { box.classList.add("none"); box.textContent = "son…"; return box; }
  const k = S.pps / (c.speed || 1);                // pixels par seconde de la source
  const vol = c.mute ? 0 : clamp((c.volume ?? 1) * trackVol("video"), 0, 2);
  box.style.backgroundImage = `url(${mediaUrl(m, "w")})`;
  box.style.backgroundSize = `${m.duration * k}px ${Math.max(8, Math.min(100, vol * 100))}%`;
  box.style.backgroundPosition = `${-(c.in || 0) * k}px center`;
  if (c.mute) box.classList.add("off");
  box.title = c.mute ? "Son coupé" : `Son de la vidéo · volume ${Math.round(vol * 100)} %`;
  return box;
}
function toggleWaves() {
  showWaves = !showWaves;
  try { localStorage.setItem("clap.waves", showWaves ? "1" : "0"); } catch (_) { /* */ }
  $("#bWaves").classList.toggle("on", showWaves);
  renderTimeline();
}
function clipBox(type, c, start, len, m, label) {
  const d = el("div", "clip");
  d.dataset.type = type; d.dataset.id = c.id;
  d.style.left = start * S.pps + "px";
  d.style.width = Math.max(4, len * S.pps) + "px";
  if (selKeys().includes(type + ":" + c.id)) d.classList.add("sel");
  d.appendChild(el("div", "lbl", esc(label ?? (m ? m.name : "")) + (type !== "text" ? ` · ${fmt(len)}` : "")));
  d.appendChild(Object.assign(el("div", "h l"), { title: "Raccourcir le début" }));
  d.appendChild(Object.assign(el("div", "h r"), { title: "Raccourcir la fin" }));
  if (c.fade_in > 0) { const f = el("div", "fade in"); f.style.width = c.fade_in * S.pps + "px"; d.appendChild(f); }
  if (c.fade_out > 0) { const f = el("div", "fade out"); f.style.width = c.fade_out * S.pps + "px"; d.appendChild(f); }
  return d;
}
function updatePlayhead(follow = false) {
  $("#playhead").style.left = S.t * S.pps + "px";
  $("#tNow").textContent = fmt(S.t);
  $("#tTotal").textContent = fmt(totalLen());
  if (S.playing || (follow && !drag)) {
    const sc = $("#tlScroll"), x = S.t * S.pps;
    if (x > sc.scrollLeft + sc.clientWidth - 40 || x < sc.scrollLeft) sc.scrollLeft = x - 60;
  }
}
function timeAtX(clientX) {
  const r = $("#tlInner").getBoundingClientRect();
  return Math.max(0, (clientX - r.left) / S.pps);
}
function trackAtY(clientY) {
  for (const t of document.querySelectorAll(".track")) {
    const r = t.getBoundingClientRect();
    if (clientY >= r.top && clientY < r.bottom) return t.dataset.track;
  }
  const tr = $("#tracks").getBoundingClientRect();
  return clientY >= tr.bottom ? "music" : null;
}
function insertIndexAt(clientX) {
  const t = timeAtX(clientX);
  const segs = segments();
  for (const s of segs) if (t < s.start + s.len / 2) return s.i;
  return segs.length;
}
function showInsertMark(index) {
  const mark = $("#insertMark");
  if (index == null) { mark.style.display = "none"; return; }
  const segs = segments();
  const t = index < segs.length ? segs[index].start : mainLen();
  const L = tracksLayout();
  mark.style.display = "block";
  mark.style.left = t * S.pps - 1 + "px";
  mark.style.top = 24 + L.main.y + "px";
  mark.style.height = L.main.h + "px";
}
function snapTimes(excludeId) {
  const ts = [0, S.t];
  for (const s of segments()) ts.push(s.start, s.start + s.len);
  for (const m of S.P.music) if (m.id !== excludeId) ts.push(m.start || 0, (m.start || 0) + clipLen(m));
  for (const x of S.P.texts) if (x.id !== excludeId) ts.push(x.start, x.end);
  return ts;
}
function snap(t, excludeId) {
  const lim = 8 / S.pps;
  let best = t, bd = lim;
  for (const s of snapTimes(excludeId)) { const d = Math.abs(s - t); if (d < bd) { bd = d; best = s; } }
  return best;
}

/* ---------- Éléments liés à une vidéo de la frise ----------
   Un texte (sous-titre, bandeau) ou un son (son séparé, voix du mode fun) lié à une vidéo
   retient le moment de la vidéo auquel il correspond : temps de la source pour une vidéo,
   secondes depuis le début pour une photo ou une image figée. Quand la vidéo bouge (réordonnée,
   coupée, raccourcie, ralentie), il la suit. */
const isStill = (sg) => sg.m.kind === "image" || !!sg.c.freeze;
function toLocal(sg, t) { return isStill(sg) ? t - sg.start : (sg.c.in || 0) + (t - sg.start) * (sg.c.speed || 1); }
function fromLocal(sg, l) { return isStill(sg) ? sg.start + l : sg.start + (l - (sg.c.in || 0)) / (sg.c.speed || 1); }
function holds(sg, l, l2) {
  const a = isStill(sg) ? 0 : (sg.c.in || 0), b = isStill(sg) ? sg.len : (sg.c.out ?? sg.m.duration);
  if (l2 != null) return l2 > a + 0.05 && l < b - 0.05;  // un texte : il suffit qu'une partie reste
  return l >= a - 0.05 && l <= b + 0.05;
}
function itemEnd(x) { return x.end != null && x.text != null ? x.end : (x.start || 0) + clipLen(x); }
/* Lie un texte ou un son à la vidéo sous son début (ou le délie s'il n'y en a pas). */
function relink(x) {
  const sg = segAt((x.start || 0) + 1e-4);
  if (!sg) { delete x.lk; delete x.off; return; }
  x.lk = { clip: sg.c.id, media: sg.c.media, a: toLocal(sg, x.start || 0) };
  if (x.text != null) x.lk.b = toLocal(sg, x.end);
  delete x.off;
}
function syncLinks() {
  const segs = segments();
  const moving = drag && drag.moved ? new Set([drag.id, ...(drag.group || []).map((g) => g.it.id)]) : new Set();
  for (const x of [...S.P.texts, ...S.P.music, ...(S.P.overlays || [])]) {
    if (!x.lk || moving.has(x.id)) continue;
    const b = x.text != null ? x.lk.b : null;
    let sg = segs.find((g) => g.c.id === x.lk.clip);
    if (!sg || !holds(sg, x.lk.a, b)) {
      // Vidéo coupée en deux, dupliquée… : le morceau qui contient ce moment.
      sg = segs.find((g) => g.c.media === x.lk.media && !g.c.freeze === !sg?.c.freeze && holds(g, x.lk.a, b)) || null;
      if (sg) x.lk.clip = sg.c.id;
    }
    if (!sg) { x.off = true; continue; }  // ce moment a été coupé : l'élément est masqué
    delete x.off;
    const start = Math.max(0, x.text != null ? Math.max(sg.start, fromLocal(sg, x.lk.a)) : fromLocal(sg, x.lk.a));
    if (x.text != null) {
      const end = x.lk.b != null ? fromLocal(sg, x.lk.b) : start + (x.end - x.start);
      x.start = round3(start);
      x.end = round3(Math.max(start + 0.1, Math.min(end, sg.start + sg.len)));
    } else x.start = round3(start);
  }
}
const round3 = (v) => Math.round(v * 1000) / 1000;

/* ---------- Sélection multiple ---------- */
S.multi = new Set();   // clés « type:id » des éléments sélectionnés (S.sel = le principal)
const LISTS = { clip: "clips", music: "music", text: "texts", overlay: "overlays" };
function keyItem(key) {
  const [type, id] = key.split(":");
  const it = (S.P[LISTS[type]] || []).find((x) => x.id === id);
  return it ? { type, id, it } : null;
}
function selKeys() {
  // La sélection multiple ne vaut que si elle contient l'élément principal : dès qu'un autre
  // élément est sélectionné ailleurs (ajout, coupe…), on revient à une sélection simple.
  const main = S.sel && findSel() ? S.sel.type + ":" + S.sel.id : null;
  if (!main) return [];
  if (!S.multi.has(main)) return [main];
  return [...S.multi].filter((k) => keyItem(k));
}
function setSelection(keys, primary) {
  S.multi = new Set(keys);
  const p = primary && keys.includes(primary) ? primary : keys[0];
  S.sel = p ? { type: p.split(":")[0], id: p.split(":")[1] } : null;
}
function marquee(e) {
  const dx = e.clientX - drag.x0, dy = e.clientY - drag.y0;
  if (!drag.moved && Math.hypot(dx, dy) < 4) return;
  drag.moved = true;
  const r = $("#tlInner").getBoundingClientRect();
  const x1 = Math.min(e.clientX, drag.x0), x2 = Math.max(e.clientX, drag.x0);
  const y1 = Math.min(e.clientY, drag.y0), y2 = Math.max(e.clientY, drag.y0);
  const m = $("#marquee");
  Object.assign(m.style, { display: "block", left: x1 - r.left + "px", top: y1 - r.top + "px", width: x2 - x1 + "px", height: y2 - y1 + "px" });
  const keys = new Set(drag.base);
  for (const c of document.querySelectorAll("#tracks .clip")) {
    const b = c.getBoundingClientRect();
    if (b.right > x1 && b.left < x2 && b.bottom > y1 && b.top < y2) keys.add(c.dataset.type + ":" + c.dataset.id);
  }
  setSelection([...keys], S.sel && keys.has(S.sel.type + ":" + S.sel.id) ? S.sel.type + ":" + S.sel.id : null);
  for (const c of document.querySelectorAll("#tracks .clip")) c.classList.toggle("sel", keys.has(c.dataset.type + ":" + c.dataset.id));
  renderTexts();
}
function selectAll() {
  setSelection([...S.P.clips.map((c) => "clip:" + c.id), ...S.P.music.map((m) => "music:" + m.id), ...S.P.texts.map((t) => "text:" + t.id)]);
  renderAll();
}
function renderMultiInspector(box, keys) {
  const items = keys.map(keyItem).filter(Boolean);
  const n = { clip: 0, music: 0, text: 0 };
  items.forEach((x) => n[x.type]++);
  box.appendChild(el("h3", "", `${items.length} éléments sélectionnés`));
  const parts = [];
  if (n.clip) parts.push(`${n.clip} vidéo/photo`);
  if (n.music) parts.push(`${n.music} son`);
  if (n.text) parts.push(`${n.text} texte`);
  box.appendChild(el("div", "sub", parts.join(" · ")));
  const sound = items.filter((x) => x.type !== "text" && M(x.it.media)?.has_audio);
  if (sound.length) {
    const avg = sound.reduce((a, x) => a + (x.it.volume ?? 1), 0) / sound.length;
    box.appendChild(slider("Volume (tous)", 0, 2, 0.05, () => avg, (v) => { sound.forEach((x) => (x.it.volume = v)); }, (v) => Math.round(v * 100) + " %"));
    const allMuted = sound.every((x) => x.it.mute);
    const r = el("div", "row");
    r.appendChild(btn(allMuted ? "🔊 Rétablir le son" : "🔇 Couper le son", () => { checkpoint(); sound.forEach((x) => (x.it.mute = !allMuted)); changed(); }));
    box.appendChild(field("Son", r));
    const chips = el("div", "chips");
    const cur = new Set(sound.map((x) => x.it.voice || ""));
    for (const [v, name] of VOICES) {
      const b = btn(name, () => { checkpoint(); sound.forEach((x) => { if (v) x.it.voice = v; else delete x.it.voice; }); changed(); syncMusic(S.playing); });
      if (cur.size === 1 && cur.has(v || "")) b.classList.add("on");
      chips.appendChild(b);
    }
    box.appendChild(field("Voix (tous)", chips));
  }
  const acts = el("div", "row");
  acts.appendChild(btn("🗑 Supprimer la sélection", deleteSel));
  box.appendChild(acts);
  box.appendChild(el("p", "help", "Fais glisser un son ou un texte sélectionné pour décaler tous les sons et textes sélectionnés. <kbd>Échap</kbd> pour désélectionner."));
}

/* Glisser dans la frise : déplacer, réordonner, raccourcir. */
let drag = null;
$("#tlInner").addEventListener("pointerdown", (e) => {
  if (e.button !== 0) return;
  const box = e.target.closest(".clip");
  if (e.target.closest("#ruler")) {
    drag = { mode: "scrub" };
    seek(timeAtX(e.clientX));
    return;
  }
  // Au doigt : glisser fait défiler la frise. Toucher un élément le sélectionne ;
  // un élément déjà sélectionné se déplace (ou se raccourcit par ses poignées).
  if (e.pointerType === "touch" && (!box || !box.classList.contains("sel"))) {
    drag = { mode: "tap", box: box ? { type: box.dataset.type, id: box.dataset.id } : null, x0: e.clientX, y0: e.clientY };
    return;
  }
  if (!box) {
    // Zone vide : cliquer place la tête de lecture, glisser dessine un rectangle de sélection.
    const add = e.ctrlKey || e.metaKey || e.shiftKey;
    drag = { mode: "marquee", x0: e.clientX, y0: e.clientY, add, base: add ? new Set(selKeys()) : new Set(), moved: false };
    return;
  }
  const type = box.dataset.type, id = box.dataset.id;
  const key = type + ":" + id;
  if (e.ctrlKey || e.metaKey || e.shiftKey) {
    // Ctrl/Maj + clic : ajouter ou retirer de la sélection.
    const keys = new Set(selKeys());
    if (keys.has(key)) keys.delete(key); else keys.add(key);
    setSelection([...keys], keys.has(key) ? key : [...keys].pop());
    renderTimeline(); renderInspector(); renderTexts();
    return;
  }
  if (!S.multi.has(key)) S.multi = new Set([key]);
  S.sel = { type, id };
  const item = findSel();
  const edge = e.target.classList.contains("l") ? "l" : e.target.classList.contains("r") ? "r" : null;
  // Plusieurs sons et textes sélectionnés : ils se déplacent ensemble.
  const group = !edge && type !== "clip" && S.multi.size > 1
    ? [...S.multi].map(keyItem).filter((g) => g && g.type !== "clip").map((g) => ({ it: g.it, start: g.type === "text" ? g.it.start : (g.it.start || 0), end: g.it.end }))
    : null;
  drag = { mode: edge ? "trim" : "move", edge, type, id, x0: e.clientX, orig: { ...item }, moved: false, group,
    grab: timeAtX(e.clientX) - (type === "text" ? item.start : type === "music" || type === "overlay" ? (item.start || 0) : 0) };
  renderTimeline(); renderInspector(); renderTexts();
});
window.addEventListener("pointercancel", () => {  // le doigt fait défiler la frise
  if (drag && (drag.mode === "tap" || drag.mode === "marquee")) { drag = null; $("#marquee").style.display = "none"; }
});
window.addEventListener("pointermove", (e) => {
  if (!drag) return;
  if (drag.mode === "tap") return;
  if (drag.mode === "scrub") { seek(timeAtX(e.clientX)); return; }
  if (drag.mode === "marquee") { marquee(e); return; }
  const dx = e.clientX - drag.x0;
  if (!drag.moved && Math.abs(dx) < 3) return;
  if (!drag.moved) { checkpoint(); drag.moved = true; }
  const item = findSel();
  if (!item) return;
  const o = drag.orig, dt = dx / S.pps;
  if (drag.mode === "move") {
    if (drag.type === "clip") {
      drag.index = insertIndexAt(e.clientX);
      showInsertMark(drag.index);
      return;
    }
    if (drag.group) {
      // Décalage commun, sans qu'aucun élément ne passe avant 0.
      const d = Math.round(Math.max(dt, -Math.min(...drag.group.map((g) => g.start))) * 1000) / 1000;
      for (const g of drag.group) {
        if (g.it.end != null && g.it.text != null) { g.it.start = g.start + d; g.it.end = g.end + d; } else g.it.start = g.start + d;
      }
      renderTimeline(); renderInspector(); renderTexts(); showFrame(S.t, false);
      return;
    }
    let start = Math.max(0, timeAtX(e.clientX) - drag.grab);
    const len = drag.type === "text" ? o.end - o.start : clipLen(o);
    const s1 = snap(start, item.id), s2 = snap(start + len, item.id) - len;
    start = Math.abs(s1 - start) <= Math.abs(s2 - start) ? s1 : s2;
    start = Math.max(0, start);
    if (drag.type === "text") { item.start = start; item.end = start + len; } else item.start = start;
  } else trim(item, o, dt, e);
  renderTimeline(); renderInspector();
  if (drag.type === "text") renderTexts(); else showFrame(S.t, false);
});
function trim(item, o, dt, e) {
  const MIN = 0.1;
  if (drag.type === "text") {
    if (drag.edge === "l") item.start = clamp(snap(o.start + dt, item.id), 0, o.end - MIN);
    else item.end = Math.max(o.start + MIN, snap(o.end + dt, item.id));
    return;
  }
  const m = M(item.media);
  if (m.kind === "image" && drag.type === "overlay") {
    const len = (o.out ?? IMAGE_LEN) - (o.in || 0);
    if (drag.edge === "r") { item.in = 0; item.out = Math.max(MIN, Math.round((len + dt) * 10) / 10); }
    else { const d = clamp(dt, -(o.start || 0), len - MIN); item.start = (o.start || 0) + d; item.in = 0; item.out = Math.round((len - d) * 10) / 10; }
    return;
  }
  if (m.kind === "image") {
    if (drag.type === "clip") {
      const len = (o.out ?? IMAGE_LEN) - (o.in || 0);
      const nl = Math.max(MIN, len + (drag.edge === "r" ? dt : -dt));
      item.in = 0; item.out = Math.round(nl * 10) / 10;
    }
    return;
  }
  const sp = drag.type === "clip" && m.kind === "video" ? (o.speed || 1) : 1;
  const oIn = o.in || 0, oOut = o.out ?? m.duration;
  if (drag.edge === "l") {
    let nin = clamp(oIn + dt * sp, 0, oOut - MIN);
    if (drag.type === "music" || drag.type === "overlay") {
      const st = (o.start || 0) + (nin - oIn);
      if (st < 0) nin = oIn - (o.start || 0);
      item.start = Math.max(0, (o.start || 0) + (nin - oIn));
    }
    item.in = nin;
  } else {
    let end = oOut + dt * sp;
    if (drag.type === "music" || drag.type === "overlay") end = (snap((o.start || 0) + (end - oIn), item.id) - (o.start || 0)) + oIn;
    item.out = clamp(end, oIn + MIN, m.duration);
  }
}
window.addEventListener("pointerup", (e) => {
  if (!drag) return;
  if (drag.mode === "tap") {
    const b = drag.box;
    drag = null;
    if (b) {
      S.multi = new Set([b.type + ":" + b.id]);
      S.sel = { type: b.type, id: b.id };
    } else {
      setSelection([]);
      seek(timeAtX(e.clientX));
    }
    renderTimeline(); renderInspector(); renderTexts();
    return;
  }
  if (drag.mode === "marquee") {
    $("#marquee").style.display = "none";
    if (!drag.moved) {  // simple clic dans le vide
      if (!drag.add) setSelection([]);
      drag = null;
      seek(timeAtX(e.clientX));
      renderTimeline(); renderInspector();
      return;
    }
    drag = null;
    renderInspector();
    return;
  }
  if (drag.mode === "move" && drag.type === "clip" && drag.moved && drag.index != null) {
    const i = S.P.clips.findIndex((c) => c.id === drag.id);
    let j = drag.index;
    if (j > i) j--;
    const [c] = S.P.clips.splice(i, 1);
    S.P.clips.splice(j, 0, c);
  }
  showInsertMark(null);
  const moved = drag.moved;
  if (moved && drag.type !== "clip") {
    const it = findSel();
    if (drag.group) drag.group.forEach((g) => relink(g.it)); else if (it) relink(it);
  }
  drag = null;
  if (moved) changed();
});
$("#tlInner").addEventListener("dblclick", (e) => {
  const box = e.target.closest(".clip");
  if (box && document.body.classList.contains("mobile")) openSheet("inspector");
  if (box && box.dataset.type === "text") { const ta = $("#inspector textarea"); if (ta) { ta.focus(); ta.select(); } }
});

/* Glisser un média de la liste vers la frise */
let dragMedia = null;
const tlScroll = $("#tlScroll");
tlScroll.addEventListener("dragover", (e) => {
  e.preventDefault();
  const track = trackAtY(e.clientY);
  document.querySelectorAll(".track").forEach((t) => t.classList.toggle("drop", t.dataset.track === track));
  if (track === "main" || track === "text") showInsertMark(insertIndexAt(e.clientX)); else showInsertMark(null);
});
tlScroll.addEventListener("dragleave", () => { document.querySelectorAll(".track").forEach((t) => t.classList.remove("drop")); showInsertMark(null); });
tlScroll.addEventListener("drop", (e) => {
  e.preventDefault();
  document.querySelectorAll(".track").forEach((t) => t.classList.remove("drop"));
  showInsertMark(null);
  const track = trackAtY(e.clientY) || "main";
  const place = { track: track === "music" ? "music" : track === "overlay" ? "overlay" : "main", index: insertIndexAt(e.clientX), time: snap(timeAtX(e.clientX)) };
  if (dragMedia) {
    const m = M(dragMedia);
    dragMedia = null;
    if (m) { checkpoint(); placeMedia([m], place); changed(); }
  } else {
    pendingDrop = { place, at: Date.now() };  // fichiers venant de l'Explorateur
  }
});
let pendingDrop = null;

/* Glisser des fichiers depuis l'Explorateur Windows dans la fenêtre */
let dragDepth = 0;
const isFiles = (e) => [...(e.dataTransfer?.types || [])].includes("Files");
window.addEventListener("dragenter", (e) => { if (isFiles(e)) { dragDepth++; document.body.classList.add("dragging"); } });
window.addEventListener("dragleave", (e) => { if (isFiles(e) && --dragDepth <= 0) { dragDepth = 0; document.body.classList.remove("dragging"); } });
window.addEventListener("dragover", (e) => e.preventDefault());
window.addEventListener("drop", (e) => { e.preventDefault(); dragDepth = 0; document.body.classList.remove("dragging"); });

/* ---------- Liste des médias ---------- */
function renderBin() {
  const bin = $("#bin");
  bin.innerHTML = "";
  $("#binEmpty").style.display = S.P.media.length ? "none" : "block";
  for (const m of S.P.media) {
    const d = el("div", "item " + m.kind + (m.missing ? " missing" : ""));
    d.draggable = !m.missing;
    d.title = m.path + (m.missing ? "\n(fichier introuvable : clique pour le retrouver)" : "\nDouble-clic : ajouter au montage");
    const th = el("div", "th");
    if (m.kind === "audio") { if (m.wave) th.style.backgroundImage = `url(${mediaUrl(m, "w")})`; else th.textContent = "♪"; }
    else if (m.thumb) th.style.backgroundImage = `url(${mediaUrl(m, "t")})`;
    else th.textContent = m.kind === "image" ? "🖼" : "🎞";
    d.appendChild(th);
    d.appendChild(el("span", "badge", { video: "Vidéo", image: "Photo", audio: "Son" }[m.kind]));
    if (m.needs_proxy && !m.proxy_ready && !m.missing) d.appendChild(el("div", "prep", m.proxy_failed ? "Aperçu indisponible" : "Préparation de l'aperçu…"));
    d.appendChild(el("div", "nm", esc(m.name)));
    d.appendChild(el("div", "meta", `<span>${m.kind === "image" ? `${m.width}×${m.height}` : fmt(m.duration, 0)}</span><span>${m.missing ? '<b class="danger">introuvable</b>' : m.kind === "video" ? m.height + "p" : ""}</span>`));
    const add = el("button", "add", "+");
    add.title = "Ajouter au montage";
    add.onclick = (e) => { e.stopPropagation(); addToTimeline(m); };
    d.appendChild(add);
    d.ondblclick = () => { if (!document.body.classList.contains("mobile")) addToTimeline(m); };
    if (m.has_video && !m.missing) {
      const ov = el("button", "add ov-add", "▣");
      ov.title = "Superposer à la tête de lecture (piste Superpositions)";
      ov.onclick = (e) => { e.stopPropagation(); checkpoint(); placeMedia([m], { track: "overlay", time: S.t }); changed(); if (closeSheets()) toast(`« ${m.name} » superposé à la tête de lecture`); };
      d.appendChild(ov);
    }
    d.onclick = async () => {
      if (!m.missing) return;
      const info = await api.relink(m.id);
      if (info) { Object.assign(m, info); changed(); toast("Fichier retrouvé"); }
    };
    d.addEventListener("dragstart", (e) => { dragMedia = m.id; e.dataTransfer.setData("text/plain", m.id); e.dataTransfer.effectAllowed = "copy"; });
    d.addEventListener("dragend", () => { dragMedia = null; });
    bin.appendChild(d);
  }
}
function addToTimeline(m) {
  if (m.missing) return;
  checkpoint();
  placeMedia([m], m.kind === "audio" ? { track: "music", time: S.P.music.length ? S.t : 0 } : { track: "main" });
  changed();
  if (closeSheets()) toast(`« ${m.name} » ajouté au montage`);
}

/* ---------- Inspecteur ---------- */
function field(label, input, out) {
  const f = el("div", "field");
  const l = el("label", "", esc(label));
  if (out) l.appendChild(out);
  f.appendChild(l);
  f.appendChild(input);
  return f;
}
function slider(label, min, max, step, get, set, show) {
  const out = el("output");
  const r = el("input");
  Object.assign(r, { type: "range", min, max, step, value: get() });
  out.textContent = show(get());
  r.oninput = () => { checkpoint("sl" + label + S.sel?.id); set(+r.value); out.textContent = show(+r.value); softChange(); };
  return field(label, r, out);
}
function softChange() {
  S.dirty = true; scheduleAutosave();
  renderTimeline(); showFrame(S.t, false); renderTexts();
  $("#tTotal").textContent = fmt(totalLen());
}
function btn(label, fn, title) { const b = el("button", "", label); b.onclick = fn; if (title) b.title = title; return b; }

function renderInspector() {
  const box = $("#inspector");
  const keys = selKeys();
  const key = keys.length > 1 ? "multi:" + keys.join(",") : S.sel ? S.sel.id : "";
  // Ne pas reconstruire le panneau pendant la saisie d'un texte (le curseur sauterait).
  if (box.dataset.for === key && document.activeElement && box.contains(document.activeElement) && document.activeElement.tagName === "TEXTAREA") return;
  box.dataset.for = key;
  box.innerHTML = "";
  $("#mInsp").classList.toggle("has", !!(S.sel || keys.length));
  if (document.body.classList.contains("mobile")) {
    const x = el("button", "sheet-close", "✕");
    x.onclick = closeSheets;
    box.appendChild(x);
  }
  if (keys.length > 1) return renderMultiInspector(box, keys);
  const item = findSel();
  if (!item) return renderProjectInfo(box);
  if (S.sel.type === "text") return renderTextInspector(box, item);
  if (S.sel.type === "overlay") return renderOverlayInspector(box, item);
  const m = M(item.media);
  const isClip = S.sel.type === "clip";
  if (isClip && item.freeze) return renderFreezeInspector(box, item, m);
  box.appendChild(el("h3", "", isClip ? (m.kind === "image" ? "Photo" : "Vidéo") : "Son"));
  box.appendChild(el("div", "sub", esc(m.name)));

  if (m.kind === "image") {
    box.appendChild(slider("Durée d'affichage", 0.5, 30, 0.5, () => item.out ?? IMAGE_LEN, (v) => { item.in = 0; item.out = v; }, (v) => v.toFixed(1) + " s"));
  } else {
    const len = m.duration;
    const row = el("div", "row");
    row.appendChild(btn("Début ici", () => setEdgeAtPlayhead(item, "in"), "Coupe le début de l'élément à la tête de lecture"));
    row.appendChild(btn("Fin ici", () => setEdgeAtPlayhead(item, "out"), "Coupe la fin de l'élément à la tête de lecture"));
    box.appendChild(field(`Extrait : ${fmt(item.in || 0)} → ${fmt(item.out ?? len)} (sur ${fmt(len)})`, row));
    if (!isClip) {
      box.appendChild(slider("Commence à", 0, Math.max(60, mainLen(), (item.start || 0) + 10), 0.1, () => item.start || 0, (v) => { item.start = v; }, (v) => fmt(v)));
    }
    if (isClip && m.kind === "video") {
      const chips = el("div", "chips");
      for (const sp of [0.25, 0.5, 1, 1.5, 2, 4]) {
        const b = btn(sp === 1 ? "Normale" : "×" + sp, () => { checkpoint(); item.speed = sp; changed(); });
        if ((item.speed || 1) === sp) b.classList.add("on");
        chips.appendChild(b);
      }
      box.appendChild(field("Vitesse", chips));
    }
    if (m.has_audio || !isClip) {
      box.appendChild(slider("Volume", 0, 2, 0.05, () => item.volume ?? 1, (v) => { item.volume = v; }, (v) => Math.round(v * 100) + " %"));
      const ck = el("label", "check", `<input type="checkbox" ${item.mute ? "checked" : ""}> Couper le son`);
      ck.querySelector("input").onchange = (e) => { checkpoint(); item.mute = e.target.checked; changed(); };
      box.appendChild(el("div", "field")).appendChild(ck);
    } else if (isClip) {
      box.appendChild(el("p", "help", "Cette vidéo n'a pas de son."));
    }
  }
  if (isClip && m.kind === "video" && m.has_audio) {
    const r = el("div", "row");
    if (item.detached && S.P.music.some((x) => x.id === item.detached)) {
      r.appendChild(btn("🔊 Aller au son séparé", () => { S.sel = { type: "music", id: item.detached }; renderAll(); }));
    } else {
      r.appendChild(btn("🔊 Séparer le son", () => detachAudio(item), "Mettre le son de cette vidéo sur la piste Son, pour le déplacer, le couper ou régler son volume à part"));
    }
    box.appendChild(field("Son", r));
  }
  if (!isClip && item.from_video) box.appendChild(el("p", "help", "Son séparé de la vidéo « " + esc(m.name) + " »."));
  if (isClip && m.width) cropField(box, item, m);
  if (isClip) {
    const chips = el("div", "chips");
    for (const [v, n, t] of [[undefined, "Entière", "Toute l'image, avec des bandes noires si la forme est différente"], ["remplir", "Remplir", "Remplit tout le cadre en recadrant les bords"], ["etirer", "Étirer", "Déforme l'image pour remplir le cadre"], ["suivre", "🎯 Suivre le visage", "Remplit le cadre, et le recadrage suit automatiquement le visage principal (idéal pour passer en portrait 9:16)"]]) {
      const b = btn(n, () => {
        if (v === "suivre") return openFollow(item);
        checkpoint(); if (v) item.fit = v; else delete item.fit; changed();
      }, t);
      if ((item.fit || undefined) === v) b.classList.add("on");
      chips.appendChild(b);
    }
    box.appendChild(field("Dans le cadre", chips));
    if (m.width && m.height) {
      const [cw, ch] = stageSize(), [iw, ih] = dims(item, m);
      const same = cw === iw && ch === ih;
      const r2 = el("div", "row");
      const b = btn(same ? `📐 Déjà à sa taille (${iw} × ${ih})` : `📐 Prendre sa taille (${iw} × ${ih})`,
        () => setCanvas(iw, ih, m.name), "La vidéo exportée aura les dimensions de cet élément");
      b.disabled = same;
      r2.appendChild(b);
      box.appendChild(field("Format du montage", r2));
    }
  }
  const len = clipLen(item);
  box.appendChild(slider(isClip ? "Fondu au début (depuis le noir)" : "Fondu au début", 0, Math.min(5, len / 2), 0.1, () => item.fade_in || 0, (v) => { item.fade_in = v; }, (v) => v.toFixed(1) + " s"));
  box.appendChild(slider(isClip ? "Fondu à la fin (vers le noir)" : "Fondu à la fin", 0, Math.min(5, len / 2), 0.1, () => item.fade_out || 0, (v) => { item.fade_out = v; }, (v) => v.toFixed(1) + " s"));
  anonSection(box, item, isClip, m);
  if (isClip && m.kind === "video" && !item.freeze) {
    const r = el("div", "row");
    r.appendChild(btn("🎬 Mode fun…", () => openFun(item), "Faux reportage, documentaire animalier, bande-annonce, télé-achat ou « À suivre… » sur cette vidéo"));
    box.appendChild(field("Mode fun", r));
  }
  const nav = el("div", "row");
  nav.appendChild(btn("⇤ Aller au début", () => goItem("start"), "Placer la tête de lecture au début de cet élément (Maj+Origine)"));
  nav.appendChild(btn("Aller à la fin ⇥", () => goItem("end"), "Placer la tête de lecture à la fin de cet élément (Maj+Fin)"));
  box.appendChild(field("Tête de lecture", nav));
  const acts = el("div", "row");
  acts.appendChild(btn("✂ Couper ici", splitAtPlayhead));
  acts.appendChild(btn("⧉ Dupliquer", duplicateSel));
  acts.appendChild(btn("🗑 Supprimer", deleteSel));
  box.appendChild(acts);
}
function cropField(box, item, m) {
  const r = el("div", "row");
  const cr = cropOf(item);
  r.appendChild(btn(cr ? "⛶ Modifier…" : "⛶ Recadrer…", () => openCrop(item, m), "Garder seulement une partie de l'image"));
  if (cr) r.appendChild(btn("↺ Image entière", () => { checkpoint(); delete item.crop; changed(); }, "Annuler le recadrage"));
  const f = field("Recadrage", r);
  if (cr) {
    const [w, h] = dims(item, m);
    f.querySelector("label, span, .lab")?.insertAdjacentHTML("beforeend", ` <span class="crop-badge">${w} × ${h}</span>`);
    if (item.fit === "suivre") box.appendChild(el("p", "help", "Le suivi du visage ne s'applique pas à un élément recadré : il remplit le cadre."));
  }
  box.appendChild(f);
}

/* ---------- Fenêtre « Recadrer » ----------
   Le cadre se règle en pixels entiers de la source, exactement comme à l'export. */
const CROP_RATIOS = [["Libre", 0], ["Original", -1], ["Montage", -2], ["16:9", 16 / 9], ["9:16", 9 / 16], ["1:1", 1], ["4:5", 4 / 5], ["4:3", 4 / 3]];
const CROP_MIN = 16;
let cropState = null;
function openCrop(item, m) {
  pause();
  const W = m.width, H = m.height, cr = cropOf(item) || { x: 0, y: 0, w: 1, h: 1 };
  const r = { x: Math.round(cr.x * W), y: Math.round(cr.y * H), w: Math.round(cr.w * W), h: Math.round(cr.h * H) };
  cropState = { item, m, r: fixCrop(r, "move", W, H), ratio: 0, fine: false, active: null };
  const img = $("#cropImg"), vid = $("#cropVid");
  // Image affichée : la photo, ou la vidéo à l'instant de la tête de lecture (sinon son début).
  if (m.kind === "image") {
    img.src = mediaUrl(m, "i"); img.hidden = false; vid.hidden = true; vid.removeAttribute("src");
  } else {
    img.hidden = true; vid.hidden = false;
    const src = playableSrc(m);
    if (src && vid.dataset.src !== src) { vid.src = src; vid.dataset.src = src; }
    const seg = segAt(S.t);
    const t = seg && seg.c === item ? (item.in || 0) + (S.t - seg.start) * (item.speed || 1)
      : (item.in || 0) + Math.max(0, S.t - (item.start ?? S.t));
    const go = () => { try { vid.currentTime = Math.min(t, (m.duration || t + 1) - 0.05); } catch (_) { /* */ } };
    if (vid.readyState >= 1) go(); else vid.onloadedmetadata = go;
  }
  const box = $("#cropRatios");
  box.innerHTML = "";
  for (const [n, v] of CROP_RATIOS) {
    const b = btn(n, () => setCropRatio(v), v === -1 ? "Forme de l'image d'origine" : v === -2 ? "Même forme que la vidéo exportée" : "");
    b.dataset.ratio = v;
    box.appendChild(b);
  }
  $("#cropFine").checked = false;
  $("#cropDlg").hidden = false;
  requestAnimationFrame(() => { layoutCrop(); drawCrop(); });
}
function cropRatioValue(v) {
  const { m } = cropState;
  if (v === -1) return m.width / m.height;
  if (v === -2) { const [w, h] = stageSize(); return w / h; }
  return v;
}
/* Cadre valide : pixels entiers, dans l'image, au moins CROP_MIN px de côté. */
function fixCrop(r, moving, W, H) {
  let { x, y, w, h } = r;
  w = clamp(Math.round(w), CROP_MIN, W); h = clamp(Math.round(h), CROP_MIN, H);
  return { x: clamp(Math.round(x), 0, W - w), y: clamp(Math.round(y), 0, H - h), w, h };
}
function layoutCrop() {
  const { m } = cropState;
  const wrap = $("#cropWrap"), fr = $("#cropFrame");
  const aw = wrap.clientWidth - 32, ah = Math.min(window.innerHeight * 0.45, 420);
  const k = Math.min(aw / m.width, ah / m.height);
  fr.style.width = Math.round(m.width * k) + "px";
  fr.style.height = Math.round(m.height * k) + "px";
}
function drawCrop(anim) {
  const { r, m, ratio, active } = cropState;
  const W = m.width, H = m.height;
  const b = $("#cropBox");
  b.classList.toggle("anim", !!anim);
  Object.assign(b.style, { left: r.x / W * 100 + "%", top: r.y / H * 100 + "%", width: r.w / W * 100 + "%", height: r.h / H * 100 + "%" });
  b.querySelectorAll("b").forEach((x) => x.classList.toggle("act", x.dataset.h === active));
  const full = r.w >= W - 1 && r.h >= H - 1;
  $("#cropInfo").textContent = full ? `Image entière : ${W} × ${H} px` : `Partie gardée : ${r.w} × ${r.h} px (sur ${W} × ${H})`;
  for (const k of ["x", "y", "w", "h"]) {
    const inp = $("#cropP" + k);
    if (document.activeElement !== inp) inp.value = r[k];
  }
  $("#cropPx").max = W - r.w; $("#cropPy").max = H - r.h; $("#cropPw").max = W; $("#cropPh").max = H;
  document.querySelectorAll("#cropRatios button").forEach((x) => x.classList.toggle("on", +x.dataset.ratio === ratio));
}
/* Plus grand cadre de la forme choisie, centré sur le cadre actuel. */
function setCropRatio(v) {
  cropState.ratio = v;
  if (v) {
    const { m, r } = cropState, W = m.width, H = m.height, a = cropRatioValue(v);
    let w = W, h = w / a;
    if (h > H) { h = H; w = h * a; }
    cropState.r = fixCrop({ w, h, x: r.x + r.w / 2 - w / 2, y: r.y + r.h / 2 - h / 2 }, "move", W, H);
  }
  drawCrop(true);
}
/* Point du cadre que montre la loupe, selon la poignée (en pixels de la source). */
function cropPoint(h) {
  const { r } = cropState;
  const x = h.includes("w") ? r.x : h.includes("e") ? r.x + r.w : r.x + r.w / 2;
  const y = h.includes("n") ? r.y : h.includes("s") ? r.y + r.h : r.y + r.h / 2;
  return [x, y];
}
/* Loupe : les vrais pixels autour du coin ou du bord que l'on règle, avec la limite du cadre. */
function drawLoupe(h) {
  const cv = $("#cropLoupe");
  if (!h || h === "move" || !cropState) { cv.classList.remove("show"); return; }
  const { m, r } = cropState, W = m.width, H = m.height;
  const src = m.kind === "image" ? $("#cropImg") : $("#cropVid");
  const nw = src.naturalWidth || src.videoWidth, nh = src.naturalHeight || src.videoHeight;
  if (!nw) return;
  const ctx = cv.getContext("2d"), S2 = cv.width, N = 28, z = S2 / N;  // 28 px de la source dans la loupe
  const [px, py] = cropPoint(h), x0 = Math.round(px) - N / 2, y0 = Math.round(py) - N / 2;
  ctx.imageSmoothingEnabled = false;
  ctx.fillStyle = "#07080b"; ctx.fillRect(0, 0, S2, S2);
  const sx = Math.max(0, x0), sy = Math.max(0, y0), ex = Math.min(W, x0 + N), ey = Math.min(H, y0 + N);
  if (ex > sx && ey > sy) {
    ctx.drawImage(src, sx * nw / W, sy * nh / H, (ex - sx) * nw / W, (ey - sy) * nh / H, (sx - x0) * z, (sy - y0) * z, (ex - sx) * z, (ey - sy) * z);
  }
  // hors du cadre : assombri
  ctx.fillStyle = "rgba(5,6,9,.6)";
  const L = (r.x - x0) * z, T = (r.y - y0) * z, R = (r.x + r.w - x0) * z, B = (r.y + r.h - y0) * z;
  ctx.beginPath(); ctx.rect(0, 0, S2, S2); ctx.rect(L, T, R - L, B - T); ctx.fill("evenodd");
  ctx.strokeStyle = "#f5b83d"; ctx.lineWidth = 2; ctx.strokeRect(L, T, R - L, B - T);
  // grille des pixels, discrète
  ctx.strokeStyle = "rgba(255,255,255,.08)"; ctx.lineWidth = 1; ctx.beginPath();
  for (let i = 1; i < N; i++) { ctx.moveTo(i * z + 0.5, 0); ctx.lineTo(i * z + 0.5, S2); ctx.moveTo(0, i * z + 0.5); ctx.lineTo(S2, i * z + 0.5); }
  ctx.stroke();
  // la loupe se place du côté opposé au point réglé, pour ne pas être sous le doigt
  const right = px < W / 2, bottom = py < H / 2;
  cv.style.left = right ? "" : "10px"; cv.style.right = right ? "10px" : "";
  cv.style.top = bottom ? "" : "10px"; cv.style.bottom = bottom ? "10px" : "";
  const txt = `${Math.round(px)} , ${Math.round(py)}`;  // position en pixels, en bas de la loupe
  ctx.font = "600 13px system-ui, sans-serif"; ctx.textAlign = "center";
  const tw = ctx.measureText(txt).width + 14;
  ctx.fillStyle = "rgba(5,6,9,.8)"; ctx.fillRect(S2 / 2 - tw / 2, S2 - 34, tw, 20);
  ctx.fillStyle = "#f5b83d"; ctx.fillText(txt, S2 / 2, S2 - 19);
  cv.classList.add("show");
}
let loupeTimer = 0;
function flashLoupe(h) { drawLoupe(h); clearTimeout(loupeTimer); loupeTimer = setTimeout(() => drawLoupe(null), 1400); }
/* Décaler le bord actif (ou tout le cadre) de d pixels. */
function nudgeCrop(dx, dy) {
  const { m, r, active, ratio } = cropState, W = m.width, H = m.height, h = active || "move";
  let { x, y, w, h: hh } = r;
  if (h === "move") { x += dx; y += dy; } else {
    let x1 = x + w, y1 = y + hh;
    if (h.includes("w")) x += dx; if (h.includes("e")) x1 += dx;
    if (h.includes("n")) y += dy; if (h.includes("s")) y1 += dy;
    x = clamp(x, 0, x1 - CROP_MIN); y = clamp(y, 0, y1 - CROP_MIN);
    x1 = clamp(x1, x + CROP_MIN, W); y1 = clamp(y1, y + CROP_MIN, H);
    w = x1 - x; hh = y1 - y;
    if (ratio) { const a = cropRatioValue(ratio); if (h === "n" || h === "s" || !dx) w = hh * a; else hh = w / a; }
  }
  cropState.r = fixCrop({ x, y, w, h: hh }, h, W, H);
  drawCrop();
  flashLoupe(h);
}
$("#cropFrame").addEventListener("pointerdown", (e) => {
  if (!cropState) return;
  const fr = $("#cropFrame"), rect = fr.getBoundingClientRect();
  const h = e.target.dataset.h || (e.target.closest("#cropBox") ? "move" : null);
  if (!h) return;
  e.preventDefault();
  fr.setPointerCapture(e.pointerId);
  fr.classList.add("drag");
  cropState.active = h === "move" ? null : h;
  const r0 = { ...cropState.r }, x0 = e.clientX, y0 = e.clientY, { m } = cropState, W = m.width, H = m.height;
  const ratio = cropState.ratio ? cropRatioValue(cropState.ratio) : 0;
  const k = (W / rect.width) * (cropState.fine ? 0.2 : 1);  // pixels de la source par pixel d'écran
  drawCrop(); drawLoupe(h);
  const mv = (ev) => {
    const dx = (ev.clientX - x0) * k, dy = (ev.clientY - y0) * k;
    let { x, y, w, h: hh } = r0;
    if (h === "move") {
      x += dx; y += dy;
    } else {
      let x1 = x + w, y1 = y + hh;
      if (h.includes("w")) x = clamp(x + dx, 0, x1 - CROP_MIN);
      if (h.includes("e")) x1 = clamp(x1 + dx, x + CROP_MIN, W);
      if (h.includes("n")) y = clamp(y + dy, 0, y1 - CROP_MIN);
      if (h.includes("s")) y1 = clamp(y1 + dy, y + CROP_MIN, H);
      w = x1 - x; hh = y1 - y;
      if (ratio) {  // forme imposée : la hauteur suit la largeur (ou l'inverse pour n / s)
        if (h === "n" || h === "s") w = hh * ratio; else hh = w / ratio;
        if (w > W) { w = W; hh = w / ratio; }
        if (hh > H) { hh = H; w = hh * ratio; }
        if (h.includes("w")) x = x1 - w; else if (h === "n" || h === "s") x = r0.x + r0.w / 2 - w / 2;
        if (h.includes("n")) y = y1 - hh;
      }
    }
    cropState.r = fixCrop({ x, y, w, h: hh }, h, W, H);
    drawCrop(); drawLoupe(h);
  };
  const up = () => {
    fr.removeEventListener("pointermove", mv); fr.removeEventListener("pointerup", up); fr.removeEventListener("pointercancel", up);
    fr.classList.remove("drag");
    drawLoupe(null);
  };
  fr.addEventListener("pointermove", mv); fr.addEventListener("pointerup", up); fr.addEventListener("pointercancel", up);
});
/* Cases en pixels : valeur tapée, ou boutons − / + (appui long : ça défile). */
function setCropField(k, v) {
  const { m, r, ratio } = cropState, W = m.width, H = m.height, n = { ...r };
  n[k] = Math.round(+v || 0);
  let moving = k === "w" ? "e" : k === "h" ? "s" : "move";
  if (ratio && (k === "w" || k === "h")) {
    const a = cropRatioValue(ratio);
    if (k === "w") n.h = n.w / a; else n.w = n.h * a;
    moving = "se";
  }
  if (k === "w") n.w = Math.min(n.w, W - n.x);
  if (k === "h") n.h = Math.min(n.h, H - n.y);
  cropState.active = k === "x" ? "w" : k === "y" ? "n" : k === "w" ? "e" : "s";
  cropState.r = fixCrop(n, moving, W, H);
  drawCrop();
  flashLoupe(cropState.active);
}
document.querySelectorAll("#cropPxs .px").forEach((row) => {
  const k = row.dataset.k, inp = row.querySelector("input");
  inp.onchange = () => setCropField(k, inp.value);
  inp.onkeydown = (e) => { if (e.key === "Enter") { setCropField(k, inp.value); inp.blur(); } };
  for (const b of row.querySelectorAll("button")) {
    const step = +b.dataset.d;
    let t = 0, iv = 0;
    const once = () => setCropField(k, cropState.r[k] + step);
    const stop = () => { clearTimeout(t); clearInterval(iv); };
    b.onpointerdown = (e) => { e.preventDefault(); once(); t = setTimeout(() => { iv = setInterval(once, 60); }, 400); };
    b.onpointerup = b.onpointerleave = b.onpointercancel = stop;
  }
});
$("#cropFine").onchange = (e) => { cropState.fine = e.target.checked; };
function closeCrop() {
  $("#cropDlg").hidden = true;
  drawLoupe(null);
  const v = $("#cropVid"); if (!v.paused) v.pause();
  cropState = null;
}
$("#cropCancel").onclick = closeCrop;
$("#cropReset").onclick = () => { cropState.ratio = 0; cropState.active = null; cropState.r = { x: 0, y: 0, w: cropState.m.width, h: cropState.m.height }; drawCrop(true); };
$("#cropOk").onclick = () => {
  const { item, r, m } = cropState, W = m.width, H = m.height;
  checkpoint();
  if (r.w >= W - 1 && r.h >= H - 1) delete item.crop;
  else item.crop = { x: +(r.x / W).toFixed(6), y: +(r.y / H).toFixed(6), w: +(r.w / W).toFixed(6), h: +(r.h / H).toFixed(6) };
  closeCrop();
  changed();
  layoutStage();
  toast(item.crop ? `Recadrage appliqué : ${r.w} × ${r.h} px` : "Image entière rétablie");
};
/* Clavier : flèches = 1 px (Maj : 10 px) sur le bord choisi, ou tout le cadre ; Échap ferme. */
window.addEventListener("keydown", (e) => {
  if (!cropState || $("#cropDlg").hidden || e.target.tagName === "INPUT") return;
  const d = e.shiftKey ? 10 : 1;
  const mv = { ArrowLeft: [-d, 0], ArrowRight: [d, 0], ArrowUp: [0, -d], ArrowDown: [0, d] }[e.key];
  if (mv) { e.preventDefault(); e.stopImmediatePropagation(); nudgeCrop(...mv); }
  else if (e.key === "Escape") { e.stopImmediatePropagation(); closeCrop(); }
}, true);
window.addEventListener("resize", () => { if (cropState) { layoutCrop(); drawCrop(); } });

function renderFreezeInspector(box, item, m) {
  box.appendChild(el("h3", "", "Image figée" + (item.fun ? ' <span class="sub-badge">mode fun</span>' : "")));
  box.appendChild(el("div", "sub", `Image de « ${esc(m.name)} » à ${fmt(item.in || 0)}`));
  box.appendChild(slider("Durée", 0.5, 60, 0.1, () => item.hold || 3, (v) => { item.hold = v; }, (v) => v.toFixed(1) + " s"));
  const ck = el("label", "check", `<input type="checkbox" ${item.fx === "sordide" ? "checked" : ""}> Noir et blanc, vignette, zoom lent`);
  ck.querySelector("input").onchange = (e) => { checkpoint(); if (e.target.checked) item.fx = "sordide"; else delete item.fx; changed(); };
  box.appendChild(field("Effet", ck));
  anonSection(box, item, true, { ...m, has_audio: false });
  box.appendChild(slider("Fondu au début (depuis le noir)", 0, Math.min(5, (item.hold || 3) / 2), 0.1, () => item.fade_in || 0, (v) => { item.fade_in = v; }, (v) => v.toFixed(1) + " s"));
  box.appendChild(slider("Fondu à la fin (vers le noir)", 0, Math.min(5, (item.hold || 3) / 2), 0.1, () => item.fade_out || 0, (v) => { item.fade_out = v; }, (v) => v.toFixed(1) + " s"));
  const acts = el("div", "row");
  acts.appendChild(btn("⧉ Dupliquer", duplicateSel));
  acts.appendChild(btn("🗑 Supprimer", deleteSel));
  box.appendChild(acts);
}
function setEdgeAtPlayhead(item, edge) {
  const m = M(item.media);
  let off;
  if (S.sel.type === "clip") {
    const seg = segments().find((s) => s.c.id === item.id);
    off = S.t - seg.start;
    if (off <= 0 || off >= seg.len) return toast("Place la tête de lecture sur cet élément", true);
    off *= m.kind === "video" ? (item.speed || 1) : 1;
  } else {
    off = S.t - (item.start || 0);
    if (off <= 0 || off >= clipLen(item)) return toast("Place la tête de lecture sur cet élément", true);
  }
  checkpoint();
  const src = (item.in || 0) + off;
  if (edge === "in") {
    if (S.sel.type === "music") item.start = S.t;
    item.in = src;
  } else item.out = src;
  if (S.sel.type === "clip" && edge === "in") {
    S.t = segments().find((s) => s.c.id === item.id).start;
  }
  changed(); seek(S.t);
}
function renderTextInspector(box, x) {
  if (x.kind === "bandeau") return renderBandeauInspector(box, x);
  box.appendChild(el("h3", "", "Texte" + (x.auto === "subs" ? '<span class="sub-badge">sous-titre auto</span>' : "")));
  box.appendChild(el("div", "sub", x.auto === "subs" ? "Créé par Whisper : corrige le texte si besoin" : "Affiché par-dessus la vidéo"));
  const ta = el("textarea");
  ta.value = x.text || "";
  ta.placeholder = "Écris ton texte…";
  ta.oninput = () => { checkpoint("tx" + x.id); x.text = ta.value; softChange(); };
  ta.onblur = () => renderTimeline();
  box.appendChild(field("Contenu", ta));
  box.appendChild(slider("Taille", 3, 25, 0.5, () => x.size || 8, (v) => { x.size = v; }, (v) => v + " %"));
  const pos = el("div", "chips");
  for (const [name, y] of [["Haut", 0.08], ["Milieu", 0.5], ["Bas", 0.9]]) {
    const b = btn(name, () => { checkpoint(); x.y = y; x.x = 0.5; changed(); });
    if (Math.abs((x.y ?? 0.85) - y) < 0.02 && Math.abs((x.x ?? 0.5) - 0.5) < 0.02) b.classList.add("on");
    pos.appendChild(b);
  }
  box.appendChild(field("Position", pos));
  box.appendChild(slider("Gauche ↔ droite", 0, 1, 0.01, () => x.x ?? 0.5, (v) => { x.x = v; }, (v) => Math.round(v * 100) + " %"));
  box.appendChild(slider("Haut ↕ bas", 0, 1, 0.01, () => x.y ?? 0.85, (v) => { x.y = v; }, (v) => Math.round(v * 100) + " %"));
  const row = el("div", "row");
  const col = el("input"); col.type = "color"; col.value = x.color || "#ffffff";
  col.oninput = () => { checkpoint("col" + x.id); x.color = col.value; softChange(); };
  row.appendChild(col);
  const ck = el("label", "check", `<input type="checkbox" ${x.box !== false ? "checked" : ""}> Fond sombre`);
  ck.querySelector("input").onchange = (e) => { checkpoint(); x.box = e.target.checked; changed(); };
  row.appendChild(ck);
  box.appendChild(field("Couleur", row));
  if (x.words && x.words.length > 1) {
    const r2 = el("div", "row");
    const ck2 = el("label", "check", `<input type="checkbox" ${x.hl ? "checked" : ""}> Mot prononcé en couleur`);
    const hc = el("input"); hc.type = "color"; hc.value = x.hl || "#ffd400";
    ck2.querySelector("input").onchange = (e) => { checkpoint(); if (e.target.checked) x.hl = hc.value; else delete x.hl; changed(); };
    hc.oninput = () => { checkpoint("hl" + x.id); x.hl = hc.value; softChange(); };
    r2.append(ck2, hc);
    box.appendChild(field("Animation (style TikTok)", r2));
  }
  const tr = el("div", "row");
  tr.appendChild(btn("Début ici", () => { if (S.t >= x.end) return toast("La tête de lecture est après la fin du texte", true); checkpoint(); x.start = S.t; relink(x); changed(); }));
  tr.appendChild(btn("Fin ici", () => { if (S.t <= x.start) return toast("La tête de lecture est avant le début du texte", true); checkpoint(); x.end = S.t; relink(x); changed(); }));
  box.appendChild(field(`Affiché de ${fmt(x.start)} à ${fmt(x.end)}`, tr));
  const nav = el("div", "row");
  nav.appendChild(btn("⇤ Aller au début", () => goItem("start"), "Maj+Origine"));
  nav.appendChild(btn("Aller à la fin ⇥", () => goItem("end"), "Maj+Fin"));
  box.appendChild(field("Tête de lecture", nav));
  const acts = el("div", "row");
  acts.appendChild(btn("⧉ Dupliquer", duplicateSel));
  acts.appendChild(btn("🗑 Supprimer", deleteSel));
  box.appendChild(acts);
  if (x.auto === "subs") {
    const all = el("div", "row");
    all.style.marginTop = "8px";
    all.appendChild(btn("Appliquer ce style à tous", () => subsToAll(x), "Même taille, couleur, position et fond pour tous les sous-titres automatiques"));
    all.appendChild(btn("Supprimer tous", deleteAllSubs, "Supprimer tous les sous-titres automatiques"));
    box.appendChild(all);
  }
}
function renderBandeauInspector(box, x) {
  box.appendChild(el("h3", "", "Bandeau JT" + (x.auto === "fun" ? ' <span class="sub-badge">mode fun</span>' : "")));
  box.appendChild(el("div", "sub", "Étiquette rouge et titre, en bas à gauche, comme au journal télévisé"));
  const k = el("input"); k.type = "text"; k.value = x.kicker || ""; k.placeholder = "FAIT DIVERS (vide : sans étiquette)";
  k.oninput = () => { checkpoint("bk" + x.id); x.kicker = k.value; softChange(); };
  box.appendChild(field("Étiquette rouge", k));
  const ta = el("textarea"); ta.value = x.text || "";
  ta.oninput = () => { checkpoint("bt" + x.id); x.text = ta.value; softChange(); };
  ta.onblur = () => renderTimeline();
  box.appendChild(field("Titre", ta));
  const tr = el("div", "row");
  tr.appendChild(btn("Début ici", () => { if (S.t >= x.end) return toast("La tête de lecture est après la fin du bandeau", true); checkpoint(); x.start = S.t; relink(x); changed(); }));
  tr.appendChild(btn("Fin ici", () => { if (S.t <= x.start) return toast("La tête de lecture est avant le début du bandeau", true); checkpoint(); x.end = S.t; relink(x); changed(); }));
  box.appendChild(field(`Affiché de ${fmt(x.start)} à ${fmt(x.end)}`, tr));
  const acts = el("div", "row");
  acts.appendChild(btn("⧉ Dupliquer", duplicateSel));
  acts.appendChild(btn("🗑 Retirer le bandeau", deleteSel));
  box.appendChild(acts);
}
function renderProjectInfo(box) {
  box.appendChild(el("h3", "", "Montage"));
  box.appendChild(el("div", "sub", S.path ? esc(S.path) : "Pas encore enregistré"));
  const [w, h] = stageSize();
  const stat = (a, b) => box.appendChild(el("div", "stat", `<span class="muted">${a}</span><span>${b}</span>`));
  stat("Durée", fmt(totalLen()));
  stat("Éléments", `${S.P.clips.length} vidéo/photo · ${S.P.music.length} son · ${S.P.texts.length} texte`);
  if (S.P.clips.length) stat("Image", `${w} × ${h}`);
  const cvRow = el("div", "row");
  cvRow.appendChild(btn(`📐 ${S.P.canvas ? S.P.canvas.w + " × " + S.P.canvas.h : "Comme la 1re vidéo"} — changer…`, openCanvas, "Formats tout faits ou taille de ton choix"));
  const fmtField = field("Taille de la vidéo", cvRow);
  fmtField.style.marginTop = "12px";
  box.appendChild(fmtField);
  box.appendChild(el("p", "help", "Astuce : sélectionne une vidéo ou une photo pour donner au montage exactement sa taille."));
  if (S.android) {
    const bg = field("Travail en arrière-plan", btn("🔋 Réglages du téléphone…", () => api.background_settings(),
      "Laisser Clap travailler quand il n'est pas à l'écran"));
    bg.style.marginTop = "12px";
    box.appendChild(bg);
    box.appendChild(el("p", "help", "Si un export ou des sous-titres s'arrêtent quand tu quittes Clap : autorise Clap "
      + "à ignorer l'optimisation de la batterie et, chez Xiaomi, Huawei, Oppo ou Vivo, son « démarrage automatique ». "
      + "Évite aussi de fermer Clap depuis les applis récentes (sur Xiaomi, verrouille-le : appui long → 🔒)."));
  }
  box.appendChild(el("div", "help", `
    <p style="margin-top:16px"><b>En 3 étapes</b></p>
    <ul>
      <li><b>Importe</b> ou glisse tes fichiers dans la fenêtre.</li>
      <li><b>Range</b>-les dans la frise, coupe ce qui ne sert pas (place la tête de lecture puis <kbd>S</kbd>, ou tire les bords d'un élément).</li>
      <li><b>Exporte</b> en vidéo (MP4) ou seulement le son (MP3, WAV…).</li>
    </ul>
    <p><b>Raccourcis</b></p>
    <ul>
      <li><kbd>Espace</kbd> lecture / pause</li>
      <li><kbd>S</kbd> couper · <kbd>Suppr</kbd> supprimer</li>
      <li><kbd>T</kbd> ajouter un texte</li>
      <li><kbd>←</kbd> <kbd>→</kbd> image par image (<kbd>Maj</kbd> : 1 s)</li>
      <li><kbd>Maj</kbd>+<kbd>Origine</kbd> / <kbd>Maj</kbd>+<kbd>Fin</kbd> début / fin de l'élément sélectionné</li>
      <li><kbd>Ctrl</kbd>+<kbd>Z</kbd> / <kbd>Ctrl</kbd>+<kbd>Y</kbd> annuler / rétablir</li>
      <li><kbd>Ctrl</kbd>+<kbd>D</kbd> dupliquer · <kbd>Ctrl</kbd>+<kbd>S</kbd> enregistrer · <kbd>Ctrl</kbd>+<kbd>E</kbd> exporter</li>
      <li><kbd>+</kbd> / <kbd>-</kbd> zoom de la frise</li>
    </ul>`));
}

/* Début et fin d'un élément dans la frise : celui sélectionné, sinon la vidéo sous la tête de lecture. */
function itemBounds() {
  const it = findSel();
  if (it && S.sel.type === "clip") { const sg = segments().find((x) => x.c.id === it.id); if (sg) return [sg.start, sg.start + sg.len]; }
  if (it && (S.sel.type === "music" || S.sel.type === "overlay")) return [it.start || 0, (it.start || 0) + clipLen(it)];
  if (it && S.sel.type === "text") return [it.start, it.end];
  const sg = segAt(S.t) || segments().slice(-1)[0];
  return sg ? [sg.start, sg.start + sg.len] : null;
}
function goItem(edge) {
  const b = itemBounds();
  if (!b) return;
  if (S.playing) pause();
  // Fin : la dernière image de l'élément (pile à la fin, on verrait déjà l'élément suivant).
  seek(edge === "start" ? b[0] : Math.max(b[0], b[1] - FRAME));
}

/* ---------- Actions ---------- */
function splitAtPlayhead() {
  const t = S.t;
  const sel = findSel();
  // Le texte ou le son sélectionné s'il est sous la tête de lecture, sinon la vidéo à cet instant.
  if (sel && S.sel.type === "text" && t > sel.start + 0.05 && t < sel.end - 0.05) {
    checkpoint();
    const b = { ...sel, id: uid(), start: t };
    sel.end = t;
    relink(sel); relink(b);
    S.P.texts.push(b); S.sel = { type: "text", id: b.id };
    return changed();
  }
  if (sel && S.sel.type === "music") {
    const off = t - (sel.start || 0);
    if (off > 0.05 && off < clipLen(sel) - 0.05) {
      checkpoint();
      const cut = (sel.in || 0) + off;
      const b = { ...sel, id: uid(), start: t, in: cut, fade_in: 0 };
      sel.out = cut; sel.fade_out = 0;
      S.P.music.splice(S.P.music.indexOf(sel) + 1, 0, b); S.sel = { type: "music", id: b.id };
      return changed();
    }
  }
  const seg = segAt(t);
  if (!seg || t - seg.start < 0.05 || seg.start + seg.len - t < 0.05) return toast("Place la tête de lecture au milieu d'un élément pour le couper", true);
  checkpoint();
  const c = seg.c;
  const off = t - seg.start;
  const b = { ...c, id: uid(), fade_in: 0 };
  if (seg.m.kind === "image") { c.out = (c.in || 0) + off; b.in = 0; b.out = seg.len - off; }
  else { const cut = (c.in || 0) + off * (c.speed || 1); c.out = cut; b.in = cut; }
  c.fade_out = 0;
  S.P.clips.splice(seg.i + 1, 0, b);
  S.sel = { type: "clip", id: b.id };
  changed();
}
function deleteSel() {
  const keys = new Set(selKeys());
  if (!keys.size) return;
  checkpoint();
  for (const [type, list] of Object.entries(LISTS)) S.P[list] = S.P[list].filter((x) => !keys.has(type + ":" + x.id));
  setSelection([]);
  changed();
  seek(S.t);
}
function duplicateSel() {
  const it = findSel();
  if (!it) return;
  checkpoint();
  const b = { ...it, id: uid() };
  if (S.sel.type === "clip") S.P.clips.splice(S.P.clips.indexOf(it) + 1, 0, b);
  else if (S.sel.type === "music") { b.start = (it.start || 0) + clipLen(it); S.P.music.push(b); }
  else if (S.sel.type === "overlay") { b.start = (it.start || 0) + clipLen(it); b.bg = JSON.parse(JSON.stringify(it.bg || {})); S.P.overlays.push(b); }
  else { const len = it.end - it.start; b.start = it.end; b.end = it.end + len; S.P.texts.push(b); }
  if (S.sel.type !== "clip") relink(b);
  S.sel = { type: S.sel.type, id: b.id };
  changed();
}
function addText() {
  checkpoint();
  const start = S.t;
  const x = { id: uid(), text: "Mon titre", start, end: start + 3, size: 8, x: 0.5, y: 0.9, color: "#ffffff", box: true };
  relink(x);
  S.P.texts.push(x);
  S.sel = { type: "text", id: x.id };
  if (S.playing) pause();
  changed();
  const ta = $("#inspector textarea");
  if (ta) { ta.focus(); ta.select(); }
}
function setZoom(v) {
  $("#zoom").value = v;
  S.pps = 4 * Math.pow(100, v / 100); // de 4 à 400 px par seconde
  renderTimeline();
}
function fitZoom() {
  const total = Math.max(totalLen(), textEnd(), 20);
  const w = $("#tlScroll").clientWidth - 40;
  const pps = clamp(w / total, 4, 400);
  setZoom(Math.round(100 * Math.log(pps / 4) / Math.log(100)));
  $("#tlScroll").scrollLeft = 0;
}

/* ---------- Projets ---------- */
function setProject(p, path) {
  pause();
  S.P = Object.assign(emptyProject(), p);
  S.path = path || null;
  S.sel = null; S.undo = []; S.redo = []; S.t = 0; S.dirty = false;
  V.forEach((v) => { v.removeAttribute("src"); v.dataset.src = ""; v.load(); });
  $("#still").dataset.src = "";
  audios.forEach((a) => a.pause()); audios.clear();
  renderAll(); fitZoom(); showFrame(0);
}
function projectName() {
  if (!S.path) return "Mon montage";
  return S.path.split(/[\\/]/).pop().replace(/\.clap$/i, "");
}
async function newProject() {
  if ((S.P.clips.length || S.P.media.length) && S.dirty && !confirm("Commencer un nouveau montage ? Le montage actuel non enregistré sera perdu.")) return;
  setProject(emptyProject(), null);
  api.autosave(S.P);
}
async function openProject() {
  const r = await api.open_project();
  if (!r) return;
  if (r.error) return toast(r.error, true);
  setProject(r.project, r.path);
  const miss = r.project.media.filter((m) => m.missing).length;
  if (miss) toast(`${miss} fichier(s) introuvable(s) : clique dessus dans « Médias » pour les retrouver`, true);
}
async function saveProject(as = false) {
  const p = await api.save_project(S.P, S.path, as);
  if (p) { S.path = p; S.dirty = false; renderTitle(); toast("Projet enregistré"); }
}
function renderCanvasBtn() {
  const [w, h] = stageSize();
  $("#bCanvas").textContent = `📐 ${w === 16 && h === 9 ? "Taille" : w + " × " + h}`;
}
function renderTitle() {
  renderCanvasBtn();
  $("#projName").innerHTML = `<b>${esc(projectName())}</b>${S.dirty && S.path ? " •" : ""}`;
}

/* ---------- Export ---------- */
const FORMATS = {
  video: [["mp4", "MP4 (conseillé, se lit partout)"], ["mkv", "MKV"], ["webm", "WebM (pour le web)"]],
  audio: [["mp3", "MP3 (conseillé)"], ["m4a", "M4A (AAC)"], ["wav", "WAV (sans perte, gros fichier)"], ["flac", "FLAC (sans perte)"]],
};
function openExport() {
  if (!S.P.clips.length && !S.P.music.length) return toast("Ajoute d'abord des éléments dans la frise", true);
  pause();
  $("#exportDlg").hidden = false;
  $("#exChoose").hidden = false; $("#exRun").hidden = true;
  setExportKind(S.P.clips.length ? S.exportKind : "audio");
}
function setExportKind(k) {
  S.exportKind = k;
  document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t.dataset.kind === k));
  const f = $("#exFormat");
  f.innerHTML = FORMATS[k].map(([v, n]) => `<option value="${v}">${n}</option>`).join("");
  $("#exResRow").hidden = k !== "video";
  updateExportSummary();
}
function updateExportSummary() {
  const k = S.exportKind;
  const dur = k === "video" ? mainLen() : totalLen();
  let s = `Durée : ${fmt(dur)}`;
  if (k === "video") {
    const [w, h] = stageSize();
    const r = $("#exRes").value;
    const H = r === "source" ? h : +r, W = Math.round(w * H / h / 2) * 2;
    s += ` · Image : ${W} × ${H}`;
    if (!S.P.clips.length) s = "Il faut au moins une vidéo ou une photo dans la piste « Vidéo ».";
    else if (musicEnd() > mainLen() + 0.5) s += " · La musique qui dépasse la fin de la vidéo sera coupée.";
  }
  $("#exSummary").textContent = s;
  $("#exGo").disabled = k === "video" && !S.P.clips.length;
}
let exportStart = 0, exportPath = "";
async function startExport() {
  const fmtv = $("#exFormat").value;
  const path = await api.choose_export_path(fmtv, projectName());
  if (!path) return;
  exportPath = path;
  const r = await api.export_start(S.P, path, { kind: S.exportKind, format: fmtv, resolution: $("#exRes").value, quality: $("#exQuality").value });
  if (!r.ok) return toast(r.message, true);
  exportStart = Date.now();
  $("#exChoose").hidden = true; $("#exRun").hidden = false; bgNote("#exRun");
  $("#exRunTitle").textContent = "Export en cours…";
  $("#exBar").style.width = "0%";
  $("#exRunText").textContent = path;
  $("#exRunActions").hidden = false; $("#exDoneActions").hidden = true;
}
function onExport(d) {
  if (d.state === "progress") {
    $("#exBar").style.width = (d.progress * 100).toFixed(1) + "%";
    const el_ = (Date.now() - exportStart) / 1000;
    const left = d.progress > 0.02 ? el_ * (1 - d.progress) / d.progress : 0;
    $("#exRunText").textContent = `${Math.round(d.progress * 100)} %` + (left ? ` · encore environ ${fmt(left, 0)}` : "");
  } else if (d.state === "done") {
    $("#exBar").style.width = "100%";
    $("#exRunTitle").textContent = "C'est prêt ! 🎉";
    const mb = (d.size / 1e6).toFixed(d.size > 1e7 ? 0 : 1);
    $("#exRunText").textContent = `${d.path} (${mb} Mo, ${fmt((Date.now() - exportStart) / 1000, 0)} d'export)`;
    $("#exRunActions").hidden = true; $("#exDoneActions").hidden = false;
  } else if (d.state === "cancelled") {
    $("#exportDlg").hidden = true;
    toast("Export annulé");
  } else if (d.state === "error") {
    $("#exChoose").hidden = false; $("#exRun").hidden = true;
    toast("L'export a échoué : " + d.message, true);
  }
}

/* ---------- Sous-titres automatiques (Whisper) ---------- */
const SAMPLE = { phrases: "Bonjour à tous et bienvenue\ndans cette vidéo", ligne: "Bonjour à tous", groupes: "BONJOUR À TOUS", tiktok: "BONJOUR À", mot: "BONJOUR" };
let subsInfo = null, subsStyle = "phrases", subsModelChosen = false;
async function openSubs() {
  if (!S.P.clips.length && !S.P.music.length) return toast("Ajoute d'abord des vidéos dans la frise", true);
  pause();
  subsInfo = await api.subtitles_status();
  const box = $("#subsStyles");
  box.innerHTML = "";
  for (const st of subsInfo.styles) {
    const b = el("button", "style-card");
    b.dataset.style = st.id;
    const mini = el("div", "mini");
    const t = el("span", st.box ? "box" : "stroke");
    t.textContent = SAMPLE[st.id] || st.label;
    t.style.fontSize = Math.max(9, st.size * 1.3) + "px";
    t.style.color = st.color;
    t.style.top = st.y * 100 + "%";
    t.style.transform = (st.box ? "translateX(-50%) " : "") + `translateY(-${st.y * 100}%)`;
    t.style.whiteSpace = "pre";
    if (st.hl) {  // aperçu : le mot prononcé est allumé
      const [a, ...rest] = (SAMPLE[st.id] || st.label).split(" ");
      t.innerHTML = `<b style="color:${esc(st.hl)}">${esc(a)}</b> ${esc(rest.join(" "))}`;
    }
    mini.appendChild(t);
    b.appendChild(mini);
    b.appendChild(el("div", "nm", esc(st.label)));
    b.onclick = () => selectSubsStyle(st.id);
    box.appendChild(b);
  }
  $("#subsLang").innerHTML = subsInfo.languages.map((l) => `<option value="${l.id}">${esc(l.label)}</option>`).join("");
  $("#subsModel").innerHTML = subsInfo.model_list.map((m) =>
    `<option value="${m.id}">${esc(m.label)} — ${m.mb >= 1000 ? (m.mb / 1000).toFixed(1) + " Go" : m.mb + " Mo"}${subsInfo.models[m.id] ? " ✓" : ""}</option>`).join("");
  const last = S.P.subs || {};
  $("#subsLang").value = last.language_asked || "fr";
  // Sur téléphone, « Rapide » (base) par défaut : « Précis » y est 3 fois plus lent. Un autre
  // modèle n'est repris que s'il a été choisi à la main.
  const lastModel = S.android && !last.modelChosen ? "" : last.model;
  $("#subsModel").value = lastModel || (S.android ? "base"
    : (subsInfo.models.small || !subsInfo.models.base ? "small" : "base"));
  selectSubsStyle(last.style || "phrases", last.opts);
  $("#subsRestyle").hidden = !(S.P.subs && S.P.subs.words && S.P.subs.words.length);
  $("#subsModel").onchange = () => { subsModelChosen = true; updateSubsNote(); };
  subsModelChosen = !!last.modelChosen;
  updateSubsNote();
  $("#subsChoose").hidden = false; $("#subsRun").hidden = true;
  $("#subsDlg").hidden = false;
}
function selectSubsStyle(id, opts) {
  subsStyle = id;
  const st = subsInfo.styles.find((x) => x.id === id) || subsInfo.styles[0];
  document.querySelectorAll(".style-card").forEach((c) => c.classList.toggle("on", c.dataset.style === id));
  $("#subsColor").value = opts?.color || st.color;
  $("#subsUpper").checked = opts?.upper ?? st.upper;
  $("#subsBox").checked = opts?.box ?? st.box;
  $("#subsPos").value = opts?.pos || "style";
  // Animation mot à mot : conseillée pour « Quelques mots », sans objet pour « Un mot ».
  $("#subsHlRow").hidden = id === "mot";
  $("#subsHl").checked = opts ? !!opts.hl : id === "groupes" || !!st.hl;
  if (opts?.hl || st.hl) $("#subsHlColor").value = opts?.hl || st.hl;
}
function updateSubsNote() {
  const m = $("#subsModel").value;
  const need = [];
  if (!subsInfo.cli) need.push("Whisper (≈ 4 Mo)");
  if (!subsInfo.models[m]) need.push(`le modèle choisi (${$("#subsModel").selectedOptions[0].text.split("— ")[1]})`);
  const n = S.P.subs?.count ? ` Les ${S.P.subs.count} sous-titres automatiques actuels seront remplacés.` : "";
  $("#subsNote").textContent = (need.length ? `La première fois, Clap télécharge ${need.join(" et ")}, une seule fois.` : "Tout est prêt.") + n;
}
function subsOpts() {
  const pos = $("#subsPos").value;
  const o = { color: $("#subsColor").value, upper: $("#subsUpper").checked, box: $("#subsBox").checked, pos };
  if ($("#subsHl").checked && subsStyle !== "mot") o.hl = $("#subsHlColor").value;
  if (pos !== "style") o.y = +pos;
  return o;
}
async function startSubs() {
  const r = await api.subtitles_start(S.P, $("#subsModel").value, $("#subsLang").value, !$("#subsNoMusic").checked);
  if (!r.ok) return toast(r.message, true);
  S.subsAsk = { model: $("#subsModel").value, modelChosen: subsModelChosen, language_asked: $("#subsLang").value, style: subsStyle, opts: subsOpts() };
  // Gardé aussi dans le navigateur : si Android ferme la page pendant le travail en arrière-plan,
  // les sous-titres gardent le style choisi quand on revient.
  try { localStorage.setItem("clapSubsAsk", JSON.stringify(S.subsAsk)); } catch (e) { /* sans importance */ }
  $("#subsChoose").hidden = true; $("#subsRun").hidden = false; bgNote("#subsRun");
  $("#subsRunTitle").textContent = "Création des sous-titres…";
  $("#subsBar").style.width = "0%"; $("#subsRunText").textContent = "Démarrage…";
}
const SUB_STEPS = { download: [0, 0.3], audio: [0.3, 0.35], whisper: [0.35, 1] };
function onSubs(d) {
  if (d.state === "progress") {
    const [a, b] = S.subsAsk && subsInfo && subsInfo.cli && subsInfo.models[S.subsAsk.model] ? { download: [0, 0], audio: [0, 0.05], whisper: [0.05, 1] }[d.step] : SUB_STEPS[d.step];
    $("#subsBar").style.width = ((a + (b - a) * d.progress) * 100).toFixed(1) + "%";
    $("#subsRunText").textContent = d.text;
  } else if (d.state === "done") {
    $("#subsDlg").hidden = true;
    if (!d.words.length) return toast("Whisper n'a reconnu aucune parole dans ce montage.", true);
    let ask = S.subsAsk;
    if (!ask) try { ask = JSON.parse(localStorage.getItem("clapSubsAsk") || "{}"); } catch (e) { ask = {}; }
    applySubs({ ...ask, words: d.words, language: d.language });
  } else if (d.state === "cancelled") {
    $("#subsDlg").hidden = true;
    toast("Création des sous-titres annulée");
  } else if (d.state === "error") {
    $("#subsChoose").hidden = false; $("#subsRun").hidden = true;
    toast("Sous-titres impossibles : " + d.message, true);
  }
}
async function applySubs(subs) {
  const items = await api.subtitles_build(subs.words, subs.style, subs.opts || {});
  checkpoint();
  items.forEach(relink);  // chaque sous-titre suit la vidéo où il est dit
  S.P.texts = S.P.texts.filter((x) => x.auto !== "subs").concat(items);
  S.P.subs = { ...subs, count: items.length };
  S.sel = null;
  changed();
  toast(`${items.length} sous-titres créés — clique sur l'un d'eux pour corriger le texte`);
}
async function restyleSubs() {
  $("#subsDlg").hidden = true;
  await applySubs({ ...S.P.subs, style: subsStyle, opts: subsOpts() });
}
function subsToAll(x) {
  checkpoint();
  for (const t of S.P.texts) if (t.auto === "subs") {
    Object.assign(t, { size: x.size, x: x.x, y: x.y, color: x.color, box: x.box });
    if (x.hl && t.words) t.hl = x.hl; else delete t.hl;
  }
  changed();
  toast("Style appliqué à tous les sous-titres");
}
function deleteAllSubs() {
  checkpoint();
  S.P.texts = S.P.texts.filter((t) => t.auto !== "subs");
  delete S.P.subs;
  S.sel = null;
  changed();
}

/* ---------- FFmpeg ---------- */
function onFfmpeg(d) {
  if (d.state === "progress") {
    $("#setupProg").hidden = false;
    $("#setupProg div").style.width = d.progress * 100 + "%";
    $("#setupText").textContent = d.text;
  } else if (d.state === "ready") {
    $("#setup").hidden = true;
    toast("FFmpeg est installé : tout est prêt !");
  } else {
    $("#bInstall").disabled = false;
    $("#bInstall").textContent = "Réessayer";
    $("#setupText").innerHTML = esc(d.message) + "<br>Tu peux aussi poser <b>ffmpeg.exe</b> et <b>ffprobe.exe</b> à côté de Clap.exe.";
  }
}

/* ---------- Événements venant de Python ---------- */
window.clapEvent = (event, data) => {
  if (event === "media") {
    const m = M(data.id);
    // Mise à jour arrivée avant la fin de l'import : gardée pour plus tard.
    if (!m) { pendingMedia.set(data.id, Object.assign(pendingMedia.get(data.id) || {}, data)); return; }
    Object.assign(m, data);
    m._v = (m._v || 0) + 1;
    if (data.proxy_ready) { shownSeg = -1; V.forEach((v) => { if (v.dataset.src && v.dataset.src.includes(m.id)) { v.dataset.src = ""; } }); showFrame(S.t, true); }
    renderBin(); renderTimeline();
  } else if (event === "dropped") {
    const place = pendingDrop && Date.now() - pendingDrop.at < 5000 ? pendingDrop.place : null;
    pendingDrop = null;
    handleImport(data, place);
  } else if (event === "export") onExport(data);
  else if (event === "ffmpeg") onFfmpeg(data);
  else if (event === "subs") onSubs(data);
  else if (event === "faces") onFaces(data);
  else if (event === "fun") onFun(data);
  else if (event === "detour") onDetour(data);
  else if (event === "voice") {
    const m = M(data.media);
    if (m) { m._voices = m._voices || {}; m._voices[data.voice] = data.ready ? true : "fail"; syncMusic(S.playing); }
    if (data.ready) toast("Voix robot prête pour l'aperçu"); else toast("Voix robot : aperçu impossible", true);
  }
};

/* ---------- Téléphone : panneaux qui s'ouvrent depuis le bas ---------- */
function setMobile() {
  // (largeur de l'écran en CSS : innerWidth peut être faussé tant que la page déborde)
  const on = matchMedia("(max-width: 899px)").matches || matchMedia("(pointer: coarse) and (max-height: 559px)").matches;
  const changedMode = document.body.classList.contains("mobile") !== on;
  document.body.classList.toggle("mobile", on);
  const lab = on ? ["📄", "📂", "💾"] : ["Nouveau", "Ouvrir", "Enregistrer"];
  ["#bNew", "#bOpen", "#bSave"].forEach((id, i) => { $(id).textContent = lab[i]; });
  if (!on) closeSheets();
  return changedMode;
}
function openSheet(name) {
  const p = name === "media" ? $("#mediaPanel") : $("#inspector");
  const other = name === "media" ? $("#inspector") : $("#mediaPanel");
  other.classList.remove("open");
  p.classList.toggle("open");
  $("#mMedia").classList.toggle("on", $("#mediaPanel").classList.contains("open"));
  $("#mInsp").classList.toggle("on", $("#inspector").classList.contains("open"));
}
function closeSheets() {
  const was = !!document.querySelector(".panel.open");
  document.querySelectorAll(".panel.open").forEach((p) => p.classList.remove("open"));
  $("#mMedia").classList.remove("on"); $("#mInsp").classList.remove("on");
  return was;
}
/* Bouton Retour d'Android : ferme d'abord une fenêtre ou un panneau ouvert. */
window.clapBack = () => {
  const modal = [...document.querySelectorAll(".modal")].find((m) => !m.hidden);
  if (modal) {
    const close = modal.querySelector("#exCancel, #exClose, #subsClose, #facesCancel, #cvCancel, #funClose, #camClose, #cropCancel");
    const visible = [...modal.querySelectorAll("#exCancel, #exClose, #subsClose, #facesCancel, #cvCancel, #funClose, #camClose, #cropCancel")].find((b) => b.offsetParent);
    if (visible || close) { (visible || close).click(); return true; }
    return true;  // export ou analyse en cours : on reste
  }
  return closeSheets();
};
async function checkBackground() {
  let st;
  try { st = await api.background_status(); } catch (e) { return; }
  if (!st || !st.interrompu) return;
  const why = st.raison ? `\nRaison donnée par Android : ${st.raison}.` : "";
  const fix = st.batterie_libre ? "Autorise aussi son démarrage automatique (Xiaomi, Huawei, Oppo, Vivo…) et ne le ferme pas depuis les applis récentes."
    : "Le téléphone limite Clap pour économiser la batterie.";
  if (confirm(`Le téléphone a fermé Clap pendant : ${st.interrompu}.${why}\n\n${fix}\n\nOuvrir les réglages du téléphone pour Clap ?`)) api.background_settings();
}
function setupAndroid() {
  document.body.classList.add("android");
  setTimeout(checkBackground, 1500);
  if (document.fonts) document.fonts.load('700 20px "Clap Texte"').then(() => { renderTexts(); }).catch(() => {});
  // Textes : « ordinateur » → « téléphone », emplacement d'export automatique.
  const walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let n = walk.nextNode(); n; n = walk.nextNode()) {
    n.nodeValue = n.nodeValue.replace(/ton ordinateur/g, "ton téléphone").replace(/l'ordinateur/g, "le téléphone");
  }
  $("#exGo").textContent = "Exporter";
  $("#exShow").textContent = "Partager";
  $("#binEmpty").innerHTML = '<div class="drop-icon">🎞</div><p>Ajoute tes <b>vidéos, photos et musiques</b></p><p class="muted">avec « + Importer » ou « Google Photos », ou partage-les vers Clap depuis la galerie</p>';
  $("#bPhotos").hidden = false;
}

/* ---------- Divers ---------- */
/** Android : on peut quitter Clap pendant un long travail, la progression est dans les notifications. */
function bgNote(sel) {
  const box = $(sel);
  if (!S.android || !box || box.querySelector(".bg-note")) return;
  box.appendChild(el("p", "bg-note", "📲 Tu peux utiliser ton téléphone en attendant : Clap continue en arrière-plan "
    + "et affiche la progression dans les notifications."));
}
function toast(msg, err = false) {
  const t = el("div", "toast" + (err ? " err" : ""));
  t.textContent = msg;
  $("#toasts").appendChild(t);
  setTimeout(() => t.remove(), err ? 6000 : 3000);
}
function renderAll() {
  renderBin(); renderTimeline(); renderInspector(); renderTitle(); layoutStage();
  if (!S.playing) showFrame(S.t, false);
  $("#bUndo").disabled = !S.undo.length; $("#bRedo").disabled = !S.redo.length;
}

/* Redimensionner la frise en tirant sa bordure du haut */
(() => {
  let y0 = null, h0 = 0;
  const wrap = document.querySelector(".timeline-wrap");
  wrap.addEventListener("pointerdown", (e) => {
    if (e.target !== wrap || e.offsetY > 6) return;
    y0 = e.clientY; h0 = wrap.offsetHeight; e.preventDefault();
  });
  window.addEventListener("pointermove", (e) => {
    if (y0 == null) return;
    const h = clamp(h0 - (e.clientY - y0), 160, window.innerHeight - 260);
    document.body.style.setProperty("--tl-h", h + "px");
    layoutStage();
  });
  window.addEventListener("pointerup", () => { y0 = null; });
})();

function bind() {
  $("#bImport").onclick = importDialog;
  $("#bPhotos").onclick = importPhotos;
  $("#bNew").onclick = newProject;
  $("#bOpen").onclick = openProject;
  $("#bSave").onclick = () => saveProject(false);
  $("#bUndo").onclick = undo; $("#bRedo").onclick = redo;
  $("#bExport").onclick = openExport;
  $("#mMedia").onclick = () => openSheet("media");
  $("#mInsp").onclick = () => openSheet("inspector");
  document.querySelectorAll("[data-close]").forEach((b) => { b.onclick = closeSheets; });
  $("#bPlay").onclick = play;
  $("#bStart").onclick = () => seek(0);
  $("#bEnd").onclick = () => seek(totalLen());
  $("#bPrevF").onclick = () => seek(S.t - FRAME);
  $("#bNextF").onclick = () => seek(S.t + FRAME);
  $("#bSelStart").onclick = () => goItem("start");
  $("#bSelEnd").onclick = () => goItem("end");
  $("#bSplit").onclick = splitAtPlayhead;
  $("#bDelete").onclick = deleteSel;
  $("#bText").onclick = addText;
  $("#bSubs").onclick = openSubs;
  $("#bFun").onclick = () => openFun(S.sel?.type === "clip" ? findSel() : null);
  $("#funGo").onclick = startFun;
  $("#funClose").onclick = () => ($("#funDlg").hidden = true);
  $("#funStop").onclick = () => { api.fun_cancel(); $("#funDlg").hidden = true; };
  $("#funExample").onclick = () => { $("#funText").value = GENRES[funGenre].example || ""; };
  $("#bCanvas").onclick = openCanvas;
  $("#exCanvas").onclick = openCanvas;
  $("#cvCancel").onclick = () => ($("#canvasDlg").hidden = true);
  $("#cvApply").onclick = applyCanvas;
  $("#cvW").oninput = readCanvasInputs;
  $("#cvH").oninput = readCanvasInputs;
  $("#cvW").onkeydown = $("#cvH").onkeydown = (e) => { if (e.key === "Enter") applyCanvas(); };
  $("#cvSwap").onclick = () => { const [w, h] = cvChoice || autoSize(); cvChoice = [h, w]; updateCanvasDlg(); };
  $("#facesStop").onclick = () => { api.faces_cancel(); $("#facesDlg").hidden = true; };
  $("#facesCancel").onclick = () => ($("#facesDlg").hidden = true);
  $("#facesApply").onclick = applyFaces;
  for (const g of ["#facesStrength", "#facesShape"]) {
    document.querySelectorAll(g + " button").forEach((b) => (b.onclick = () => document.querySelectorAll(g + " button").forEach((x) => x.classList.toggle("on", x === b))));
  }
  $("#subsGo").onclick = startSubs;
  $("#subsClose").onclick = () => ($("#subsDlg").hidden = true);
  $("#bCam").onclick = openCam;
  $("#camClose").onclick = () => ($("#camDlg").hidden = true);
  for (const id of ["camOn", "camRec", "camDate", "camSon", "camJour", "camHeure"]) $("#" + id).onchange = camFromDialog;
  $("#camUsure").oninput = camFromDialog;
  $("#subsStop").onclick = () => api.subtitles_cancel();
  $("#subsRestyle").onclick = restyleSubs;
  $("#zoom").oninput = (e) => setZoom(+e.target.value);
  $("#bFit").onclick = fitZoom;
  $("#bWaves").onclick = toggleWaves;
  $("#bWaves").classList.toggle("on", showWaves);
  $("#bInstall").onclick = () => { $("#bInstall").disabled = true; $("#bInstall").textContent = "Installation…"; api.install_ffmpeg(); };
  document.querySelectorAll(".tab").forEach((t) => (t.onclick = () => setExportKind(t.dataset.kind)));
  $("#exRes").onchange = updateExportSummary;
  $("#exCancel").onclick = () => ($("#exportDlg").hidden = true);
  $("#exGo").onclick = startExport;
  $("#exStop").onclick = () => api.export_cancel();
  $("#exClose").onclick = () => ($("#exportDlg").hidden = true);
  $("#exShow").onclick = () => api.show_in_folder(exportPath);
  $("#exOpen").onclick = () => api.open_file(exportPath);
  $("#stage").onclick = (e) => { if (!e.target.closest(".ov")) play(); };
  $("#tlScroll").addEventListener("wheel", (e) => {
    if (!e.ctrlKey) return;
    e.preventDefault();
    const sc = $("#tlScroll"), t = timeAtX(e.clientX), x = e.clientX - sc.getBoundingClientRect().left;
    setZoom(clamp(+$("#zoom").value + (e.deltaY < 0 ? 6 : -6), 0, 100));
    sc.scrollLeft = t * S.pps - x;
  }, { passive: false });
  window.addEventListener("resize", () => { layoutStage(); renderTimeline(); });
  window.addEventListener("keydown", (e) => {
    const tag = (e.target.tagName || "").toLowerCase();
    if (tag === "textarea" || (tag === "input" && !["range", "checkbox", "color"].includes(e.target.type)) || tag === "select") return;
    const k = e.key.toLowerCase();
    const ctrl = e.ctrlKey || e.metaKey;
    if (!$("#canvasDlg").hidden) { if (k === "escape") $("#canvasDlg").hidden = true; return; }
    if (!$("#funDlg").hidden) { if (k === "escape" && !$("#funChoose").hidden) $("#funDlg").hidden = true; return; }
    if (!$("#exportDlg").hidden || !$("#setup").hidden || !$("#subsDlg").hidden || !$("#facesDlg").hidden) {
      if (k === "escape" && !$("#facesChoose").hidden) $("#facesDlg").hidden = true;
      if (k === "escape" && !$("#exChoose").hidden) $("#exportDlg").hidden = true;
      if (k === "escape" && !$("#subsChoose").hidden) $("#subsDlg").hidden = true;
      return;
    }
    if (ctrl && k === "z" && !e.shiftKey) undo();
    else if (ctrl && (k === "y" || (k === "z" && e.shiftKey))) redo();
    else if (ctrl && k === "s") saveProject(e.shiftKey);
    else if (ctrl && k === "o") openProject();
    else if (ctrl && k === "e") openExport();
    else if (ctrl && k === "d") duplicateSel();
    else if (ctrl && k === "a") selectAll();
    else if (ctrl && k === "i") importDialog();
    else if (ctrl) return;
    else if (k === " ") play();
    else if (k === "s") splitAtPlayhead();
    else if (k === "t") addText();
    else if (k === "delete" || k === "backspace") deleteSel();
    else if (k === "arrowleft") seek(S.t - (e.shiftKey ? 1 : FRAME));
    else if (k === "arrowright") seek(S.t + (e.shiftKey ? 1 : FRAME));
    else if (k === "home" && e.shiftKey) goItem("start");
    else if (k === "end" && e.shiftKey) goItem("end");
    else if (k === "home") seek(0);
    else if (k === "end") seek(totalLen());
    else if (k === "+" || k === "=") setZoom(clamp(+$("#zoom").value + 8, 0, 100));
    else if (k === "-") setZoom(clamp(+$("#zoom").value - 8, 0, 100));
    else if (k === "escape") { setSelection([]); renderAll(); }
    else return;
    e.preventDefault();
  });
  window.addEventListener("beforeunload", () => api && api.autosave(S.P));
}

async function start() {
  api = bridge();
  bind();
  setZoom(40);
  const st = await api.get_state();
  S.base = st.base;
  S.android = !!st.android;
  if (S.android) setupAndroid();
  setMobile();
  window.addEventListener("resize", () => { if (setMobile()) renderAll(); else layoutStage(); });
  document.title = `Clap ${st.version}`;
  if (!st.ffmpeg) $("#setup").hidden = false;
  if (st.autosave && (st.autosave.clips.length || st.autosave.music.length || st.autosave.media.length)) {
    setProject(st.autosave, null);
    S.dirty = true;
    renderTitle();
    toast("Ton dernier montage a été rouvert");
  } else renderAll();
  requestAnimationFrame(() => { layoutStage(); fitZoom(); });
}
if (window.pywebview && window.pywebview.api) start();
else {
  let started = false;
  const go = () => { if (!started) { started = true; start(); } };
  window.addEventListener("pywebviewready", go);
  setTimeout(() => { if (!window.pywebview) go(); }, 400);
}
