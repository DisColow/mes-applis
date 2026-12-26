"""Fabrique neuf scènes pour ScenesTest : une personne à retrouver parmi trois autres, avec de la musique.

    pip install numpy soundfile librosa huggingface_hub
    python scenes.py dossier
    TRAQUE_SCENES=dossier TRAQUE_NUMEROS=0,1,2 ./gradlew testDebugUnitTest --tests '*ScenesTest*'

Voix : GTSinger (douze personnes qui disent et chantent les mêmes chansons, licence non commerciale : ne rien versionner).
Musique : exemples de librosa. Scènes : 0, 3, 6 parole ; 1, 4, 7 chant, musique aussi forte que la voix ; 2, 5, 8 les deux.
Fichiers produits : N_mix.wav, N_extrait_parle.wav, N_extrait_chante.wav et N.verite (dix signes par seconde : X la personne, o une autre, . personne).
"""
import glob, os, random, sys
import librosa, numpy as np, soundfile as sf
from concurrent.futures import ThreadPoolExecutor
from huggingface_hub import HfApi, hf_hub_download

OUT = sys.argv[1]; RATE = 44100; REPO = "GTSinger/GTSinger"
PEOPLE = ["French/FR-Soprano-1", "French/FR-Tenor-1", "English/EN-Alto-1", "English/EN-Alto-2", "English/EN-Tenor-1", "German/DE-Soprano-1", "German/DE-Tenor-1",
          "Spanish/ES-Bass-1", "Spanish/ES-Soprano-1", "Italian/IT-Bass-1", "Italian/IT-Bass-2", "Italian/IT-Soprano-1"]


def fetch():
    api = HfApi(); tree = lambda p, **k: [x.path for x in api.list_repo_tree(REPO, p, repo_type="dataset", **k)]; files = []
    for s in PEOPLE:
        for technique in tree(s)[:3]:
            f = [p for p in tree(tree(technique)[0], recursive=True) if p.endswith(".wav")]
            said = [p for p in f if "Paired_Speech" in p]; plain = [p for p in f if "Control" in p]
            files += said[:4] + plain[:4] + [p for p in f if p not in said and p not in plain][:2]
    with ThreadPoolExecutor(8) as pool: list(pool.map(lambda p: hf_hub_download(REPO, p, repo_type="dataset", local_dir=f"{OUT}/voix"), files))


def load(f): return librosa.load(f, sr=RATE, mono=True)[0]
def trim(f): return librosa.effects.trim(load(f), top_db=35)[0]


def split(person, kind):
    """L'extrait vient d'une chanson, la scène des autres."""
    clips = [f for f in sorted(glob.glob(glob.escape(person) + "/**/*.wav", recursive=True)) if ("Paired" in f) == (kind == "parle")]
    technique = lambda f: os.path.relpath(f, person).split(os.sep)[0]
    return [f for f in clips if technique(f) == technique(clips[0])], [f for f in clips if technique(f) != technique(clips[0])]


def scene(k, people, music):
    r = random.Random(k); who = people[k * 5 % len(people)]; others = r.sample([p for p in people if p != who], 3); style = k % 3
    kinds = [["parle"], ["chante"], ["parle", "chante"]][style]; items = []
    for p, n in [(who, 8)] + [(o, 4) for o in others]:
        for kind in kinds:
            c = split(p, kind)[1]; r.shuffle(c); items += [(p, f) for f in c[:n if style < 2 else n // 2 + 1]]
    r.shuffle(items); out = []; truth = []; at = 0
    for p, f in items:
        x = trim(f); x = x / np.sqrt((x ** 2).mean()) * 0.08; gap = int(r.uniform(0.15, 2.5) * RATE); out += [np.zeros(gap), x]; at += gap
        truth.append((at / RATE, (at + len(x)) / RATE, p == who)); at += len(x)
    v = np.concatenate(out + [np.zeros(RATE * 6)]); m = np.resize(music[k % 2], len(v)); m = m / np.sqrt((m ** 2).mean()) * [0.015, 0.08, 0.05][style]
    y = v + m; sf.write(f"{OUT}/{k}_mix.wav", np.stack([y, y], 1), RATE, subtype="PCM_16")
    n = len(v) // 4410; loud = np.sqrt((v[:n * 4410].reshape(n, -1) ** 2).mean(1)) > 0.08 * 10 ** (-28 / 20); t = ["."] * n
    for a, b, mine in truth:
        for i in range(int(a * 10), min(n, int(b * 10))):
            if loud[i]: t[i] = "X" if mine else "o"
    open(f"{OUT}/{k}.verite", "w").write("".join(t))
    for kind in ("parle", "chante"):
        x = np.concatenate([np.r_[trim(f), np.zeros(8820)] for f in split(who, kind)[0][:4]])[:30 * RATE]; sf.write(f"{OUT}/{k}_extrait_{kind}.wav", x, RATE, subtype="PCM_16")
    print(k, os.path.basename(who), f"{len(v) / RATE:.0f} s")


os.makedirs(OUT, exist_ok=True); fetch()
people = sorted(glob.glob(f"{OUT}/voix/*/*")); music = [load(librosa.ex(n)) for n in ("vibeace", "choice")]
for k in range(9): scene(k, people, music)
