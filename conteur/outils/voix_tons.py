"""Fabrique les tons des voix naturelles : tons-naturels.bin (8 x 192 nombres), livré dans l'appli.

Ce qui change dans l'empreinte d'une même personne entre une phrase neutre et la même phrase dite en colère, triste…,
en moyenne sur 48 acteurs de CREMA-D (licence ODbL), plus l'écart entre une voix et sa version chuchotée (calculée
sur les extraits de voix_timbres.py : le timbre est gardé, la vibration des cordes vocales remplacée par du bruit).
Ajouté à n'importe quelle voix, cet écart lui donne le ton sans la changer de personne.

    pip install torch transformers librosa    # avec zonos3_mini
    python3 voix_tons.py dossier_AudioWAV_de_CREMA-D dossier_des_extraits tons-naturels.bin
"""
import glob, sys
import librosa, numpy as np, torch
from scipy.signal import lfilter
from transformers import AutoProcessor, Zonos3MiniForConditionalGeneration

# Dans l'ordre de l'énumération Tone (Tone.kt).
TONES = [dict(SAD=1.8, SOU=.45), dict(SOU=.7), dict(SOU=1.5), dict(ANG=2.), dict(ANG=1.4), dict(SAD=2.2), dict(HAP=2.2), dict(FEA=2.2)]


def whisper(a):
    a = librosa.resample(a, orig_sr=44100, target_sr=16000)
    dice, n, window, out = np.random.default_rng(0), 400, np.hanning(400), np.zeros(len(a) + 400)
    for i in range(0, len(a) - n, 100):
        x = a[i:i + n] * window; power = np.sqrt((x ** 2).mean())
        if power < 1e-4: continue
        shape = librosa.lpc(x + 1e-6 * dice.normal(size=n), order=18)
        y = lfilter([1, -.6], [1], lfilter([1], shape, dice.normal(size=n))) * window
        out[i:i + n] += y * power / (np.sqrt((y ** 2).mean()) + 1e-9)
    return librosa.resample(out / abs(out).max() * .5, orig_sr=16000, target_sr=44100)


if __name__ == '__main__':
    name = 'Zyphra/ZONOS3-Mini'
    prepare, model = AutoProcessor.from_pretrained(name).feature_extractor, Zonos3MiniForConditionalGeneration.from_pretrained(name, dtype=torch.float32)
    def print_of(a):
        with torch.no_grad(): return model.get_speaker_embeddings(prepare(a.astype('f'), sampling_rate=44100, return_tensors='pt')['input_features']).speaker_embeddings[0].numpy()
    def actor(who, mood):
        files = sorted(glob.glob(f'{sys.argv[1]}/{who}_*_{mood}_*.wav'), key=lambda f: (not f.endswith('_HI.wav'), f))[:3]
        a = np.concatenate([librosa.effects.trim(librosa.load(f, sr=44100)[0], top_db=30)[0] for f in files])
        return print_of(a / abs(a).max() * .6)
    gaps = {m: [] for m in ('ANG', 'SAD', 'HAP', 'FEA', 'SOU')}
    for who in range(1001, 1049):
        plain = actor(who, 'NEU')
        for m in ('ANG', 'SAD', 'HAP', 'FEA'): gaps[m].append(actor(who, m) - plain)
    for f in glob.glob(f'{sys.argv[2]}/*_enhanced.wav'):
        a = librosa.load(f, sr=44100)[0]; gaps['SOU'].append(print_of(whisper(a)) - print_of(a))
    np.array([sum(k * np.mean(gaps[m], 0) for m, k in t.items()) for t in TONES], '<f4').tofile(sys.argv[3])
