"""Fait parler les fichiers produits par voix_ia.py, comme le fait l'appli (NaturalVoice.kt), et mesure le temps.

    pip install numpy onnxruntime==1.28.0 "tokenizers<0.23"
    python3 voix_essai.py dossier voix.bin [phrase] [sortie.wav]
"""
import bisect, sys, time, wave
import numpy as np, onnxruntime as ort, tokenizers

SILENCE = [1918, 746, 3544, 234, 1267, 2914, 3944, 2849, 326, 1337]
RATES = [6.546, 8.182, 9.273, 10.31, 11.054, 11.667, 12.193, 12.656, 13.083, 13.476, 13.846, 14.196, 14.53, 14.887, 15.193, 15.517, 15.865, 16.208, 16.579, 16.972, 17.411, 17.898, 18.434, 19.069, 19.818, 20.816, 22.286, 24.722, 29.25]
BOS, EOS = 4097, 4096


class Voice:
    def __init__(self, folder, threads=2):
        o = ort.SessionOptions(); o.intra_op_num_threads = threads
        self.step, self.head, self.sound = [ort.InferenceSession(f'{folder}/{n}.onnx', o) for n in ('pas', 'tete', 'son')]
        self.words = tokenizers.Tokenizer.from_file(f'{folder}/tokenizer.json')

    def frames(self, text, voice, seed, rate, least, most):
        """Les trames de codes, ou rien si le modèle s'emballe. Le code n d'une trame décrit le son n trames plus tôt."""
        dice = np.random.default_rng(seed)
        # Voix, puis réglages : volume (-20 LUFS), bande passante (20 kHz), débit ; puis le texte.
        ids = [8197, 8204, 8218, 8220 + bisect.bisect_right(RATES, rate)] + self.words.encode(text).ids
        state = dict(conv=np.zeros((9, 1536, 3), np.float32), memoire=np.zeros((9, 4, 128, 128), np.float32), cles=np.zeros((2, 4, 0, 32), np.float32), valeurs=np.zeros((2, 4, 0, 32), np.float32))
        at = 0
        def step(kind, token, frame):
            nonlocal state, at
            h, *new = self.step.run(None, dict(sorte=np.array([kind]), jeton=np.array([token]), voix=voice[None], trame=np.array(frame), position=np.array([at]), **state))
            state = dict(zip(state, new)); at += 1
            return h
        for k in ids: step(1 if k == 8197 else 0, k, [BOS] * 10)
        out = [[SILENCE[q] if q <= i else BOS for q in range(10)] for i in range(3)]
        for f in out: h = step(2, 0, f)
        end = None
        for n in range(most):
            scores = self.head.run(None, dict(etat=h))[0]; frame = []
            scores[:, BOS:] = -np.inf
            if n < least: scores[:, EOS] = -np.inf
            for q in range(10):
                s = scores[q]
                if q < 6:
                    seen = list({f[q] for f in out[3:][-96:]} - {EOS})
                    if seen: s[seen] = np.where(s[seen] > 0, s[seen] / 2.4, s[seen] * 2.4)
                best = np.argsort(-s)[:80]; p = np.exp((s[best] - s[best[0]]) / .75); p /= p.sum()
                k = int(np.searchsorted(np.cumsum(p), .69)) + 1
                frame.append(int(best[dice.choice(k, p=p[:k] / p[:k].sum())]))
                if frame[q] == EOS: end = min(len(out) - q, len(out) if end is None else end)
            out.append(frame)
            if len(out) > 11 and EOS in out[-11]: break
            h = step(2, 0, frame)
        else: return None
        out = np.array(out); n = min(len(out) - 9, end)
        return np.stack([out[q:q + n, q] for q in range(10)], 1)

    def say(self, text, voice, speed=1.):
        """Le modèle s'arrête à la durée annoncée, fini ou non : on refait, plus large, une phrase dont la fin est coupée."""
        if text[-1].isalnum(): text += '.'
        size, best, room = len(text.encode()), None, 1.
        for seed in range(6):
            length = (.5 + size / 16) * room / speed
            f = self.frames(text, voice, seed, max(7, size / length), int(7 * length), int(15 * (1.6 * length + .8)))
            if f is None: room *= .88; continue
            y = self.sound.run(None, dict(codes=f))[0]; end = ending(y)
            if best is None or end < best[0]: best = end, y
            if end < .18: break
            room *= 1.08
        if best is None: raise RuntimeError('le modèle s’emballe')
        self.tries = seed + 1, best[0]
        return best[1]


def ending(y):
    """Force du son dans les derniers 40 ms, par rapport aux passages forts : proche de 0 si la phrase est finie."""
    e = np.sqrt((y[:len(y) // 883 * 883].reshape(-1, 883) ** 2).mean(1))
    return e[-2:].max() / np.sort(e)[int(len(e) * .9)]


if __name__ == '__main__':
    voices = np.fromfile(sys.argv[2], np.float32).reshape(-1, 192)
    text = sys.argv[3] if len(sys.argv) > 3 else "La vieille horloge du salon sonna onze coups, puis le silence retomba sur la maison."
    for threads in (1, 2, 4):
        t = time.time(); v = Voice(sys.argv[1], threads); t1 = time.time(); y = v.say(text, voices[8]); t2 = time.time()
        codes = np.zeros((150, 10), np.int64); v.sound.run(None, dict(codes=codes)); t3 = time.time()
        print(f'{threads} fil(s) : ouverture {t1 - t:.1f} s, {len(y) / 44160:.1f} s de voix en {t2 - t1:.1f} s ({(t2 - t1) / len(y) * 44160:.2f} par seconde), dont son {(t3 - t2) / 10:.2f}', flush=True)
    if len(sys.argv) > 4:
        with wave.open(sys.argv[4], 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(44160); w.writeframes((np.clip(y * .708, -1, 1) * 32767).astype('<i2').tobytes())
