"""Convertit l'encodeur de voix de ZONOS3-Mini (Zyphra, Apache 2.0) pour ONNX Runtime sur téléphone.

    pip install torch torchaudio onnx==1.24.0 onnxruntime==1.28.0 onnxscript soundfile librosa
    pip install https://codeload.github.com/huggingface/transformers/tar.gz/refs/heads/main     # avec zonos3_mini
    python3 empreinte.py dossier_du_modele empreinte.onnx [extrait.wav ...]

empreinte.onnx : du son à 16 000 Hz (entre -1 et 1) vers l'empreinte d'une voix, 192 nombres. L'analyse du son (banc
de filtres de Kaldi) est dans le graphe. Avec des extraits, compare le résultat à celui du modèle d'origine.
"""
import sys, time
import numpy as np, onnx, torch
from transformers import Zonos3MiniFeatureExtractor, Zonos3MiniForConditionalGeneration

N, HOP, FFT = 400, 160, 512


def attention(self, hidden_states, attention_mask=None, **_):
    """La même attention, avec des tailles fixes : le traceur d'ONNX fige sinon la durée de l'extrait."""
    q, k, v = [f(hidden_states).reshape(1, -1, self.num_heads, self.head_dim).transpose(1, 2) for f in (self.q_proj, self.k_proj, self.v_proj)]
    y = (q @ k.transpose(2, 3) * self.scaling).softmax(-1) @ v
    return self.out_proj(y.transpose(1, 2).reshape(1, -1, self.embed_dim)), None


def forward(self, x):
    """Un bloc, réécrit pour la même raison."""
    frames = x.shape[-1]; before = x.transpose(1, 2).flatten(1, 2)
    for b in self.res_blocks: x = b(x)
    if self.reduce_conv is not None: x = self.reduce_norm(self.reduce_conv(x))
    channels, bins = int(x.shape[1]), int(x.shape[2])
    f = x.transpose(1, 2).flatten(1, 2)
    x = self.reduce_layer_norm(self.reduce_proj(f).transpose(1, 2))
    x = self.layer(x + self.pos_conv(x))
    x = f + self.expansion_proj(x.transpose(1, 2))
    if self.time_stride > 1: x = x[..., None].expand(-1, -1, -1, self.time_stride).flatten(2)[..., :frames]
    return (x + before).reshape(1, bins, channels, -1).transpose(1, 2)


class Print(torch.nn.Module):
    def __init__(self, encoder, features):
        super().__init__()
        self.encoder = encoder
        # Moyenne retirée, préaccentuation, fenêtre et Fourier ne font qu'une seule matrice, donc une convolution.
        flat = torch.eye(N, dtype=torch.float64) - 1 / N
        back = torch.zeros(N, N, dtype=torch.float64); back[0, 0] = 1
        for i in range(1, N): back[i, i - 1] = 1
        m = torch.hamming_window(N, periodic=False, dtype=torch.float64)[:, None] * ((torch.eye(N, dtype=torch.float64) - features.preemphasis * back) @ flat)
        w = 2 * np.pi * torch.arange(FFT // 2 + 1, dtype=torch.float64)[:, None] * torch.arange(N, dtype=torch.float64)[None] / FFT
        self.register_buffer('filters', (torch.cat([torch.cos(w), torch.sin(w)]) @ m * features.waveform_scale)[:, None].float())
        self.register_buffer('mel', features.mel_filters.float())

    def forward(self, son):
        y = torch.nn.functional.conv1d(son[None, None], self.filters, stride=HOP)
        re, im = y[:, :FFT // 2 + 1], y[:, FFT // 2 + 1:]
        x = torch.log(((re * re + im * im).transpose(1, 2) @ self.mel).clamp(min=1.1920929e-07))
        return self.encoder._embed(x - x.mean(1, keepdim=True))


if __name__ == '__main__':
    model = Zonos3MiniForConditionalGeneration.from_pretrained(sys.argv[1], dtype=torch.float32).eval()
    features = Zonos3MiniFeatureExtractor()
    net = Print(model.model.speaker_encoder if hasattr(model.model, 'speaker_encoder') else model.speaker_encoder, features).eval()
    for m in net.encoder.modules():
        kind = type(m).__name__
        if kind.endswith('SpeakerEncoderAttention'): m.original, m.forward = m.forward, attention.__get__(m)
        if kind.endswith('SpeakerEncoderMectBlock'): m.original, m.forward = m.forward, forward.__get__(m)
    with torch.no_grad():
        torch.onnx.export(net, (torch.randn(16000 * 7),), sys.argv[2], input_names=['son'], output_names=['empreinte'], dynamic_axes={'son': {0: 'echantillons'}}, opset_version=17, dynamo=False)
    m = onnx.load(sys.argv[2])
    m.metadata_props.add(key='source', value='Zyphra ZONOS3-Mini, encodeur de voix, Apache-2.0, converti pour Écho')
    onnx.save(m, sys.argv[2])
    for m in net.encoder.modules():
        if hasattr(m, 'original'): m.forward = m.original
    import librosa, onnxruntime as ort
    o = ort.SessionOptions(); o.intra_op_num_threads = 4
    s = ort.InferenceSession(sys.argv[2], o)
    for f in sys.argv[3:]:
        a = librosa.load(f, sr=44100)[0]
        x = features(a, sampling_rate=44100, return_tensors='pt')
        with torch.no_grad(): want = net.encoder(x['input_features']).speaker_embeddings[0].numpy()
        b = features._resample(torch.tensor(a)[None])[0].numpy()[:960000]
        t = time.time(); got = s.run(None, dict(son=b))[0][0]; t = time.time() - t
        print(f, f'{len(b) / 16000:.1f} s, norme {np.linalg.norm(want):.2f}, écart max {abs(got - want).max():.1e}, ressemblance {got @ want / np.linalg.norm(got) / np.linalg.norm(want):.6f}, {t:.2f} s de calcul')
        assert abs(got - want).max() < .02, 'la conversion change le résultat'
