"""Fabrique les 30 voix naturelles : voix-naturelles.bin (30 x 192 nombres), livré dans l'appli.

Chacune est la moyenne des empreintes de deux lecteurs du corpus CML-TTS (livres audio du domaine public, CC BY 4.0,
extraits nettoyés par Kyutai) : une voix nouvelle, qui n'est celle de personne. Elles sont rangées pour que chaque
numéro garde le genre et la hauteur relative de la voix légère du même numéro (voir Casting.kt).

    pip install torch transformers librosa    # avec zonos3_mini
    python3 voix_timbres.py dossier_des_extraits voix-naturelles.bin
"""
import glob, sys
import librosa, numpy as np, torch
from transformers import AutoProcessor, Zonos3MiniForConditionalGeneration

# https://huggingface.co/kyutai/tts-voices, cml-tts/fr/<nom>_enhanced.wav ; les noms sont ceux des lecteurs du corpus.
PAIRS = [
    (7400, 7762), (10087, 6318), (2465, 5476), (12977, 7591), (10177, 12205),
    (2223, 4482), (1406, 2114), (2114, 2216), (5790, 7601), (4193, 4482),
    (12977, 7400), (10177, 7591), (2154, 6318), (10087, 7591), (2465, 5830),
    (3267, 577), (5207, 5476), (3267, 5207), (12205, 579), (12080, 2465),
    (2223, 928), (2216, 4482), (4937, 928), (5790, 9834), (2223, 5790),
    (296, 7601), (4193, 9834), (4193, 8128), (1406, 2216), (2114, 296),
]

if __name__ == '__main__':
    name = 'Zyphra/ZONOS3-Mini'
    prepare, model = AutoProcessor.from_pretrained(name).feature_extractor, Zonos3MiniForConditionalGeneration.from_pretrained(name, dtype=torch.float32)
    def print_of(reader):
        sound = librosa.load(glob.glob(f'{sys.argv[1]}/{reader}_*_enhanced.wav')[0], sr=44100)[0]
        with torch.no_grad(): e = model.get_speaker_embeddings(prepare(sound, sampling_rate=44100, return_tensors='pt')['input_features']).speaker_embeddings[0].numpy()
        return e / np.linalg.norm(e)
    prints = {r: print_of(r) for r in sorted({r for p in PAIRS for r in p})}
    voices = [prints[a] + prints[b] for a, b in PAIRS]
    np.array([v / np.linalg.norm(v) * 4.4 for v in voices], '<f4').tofile(sys.argv[2])
