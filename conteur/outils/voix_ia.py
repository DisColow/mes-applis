"""Convertit ZONOS3-Mini (Zyphra, Apache 2.0) pour ONNX Runtime sur téléphone.

Les graphes sont construits directement depuis les poids, avec des opérations présentes dans ONNX Runtime 1.28 (celui
de l'appli) : experts en 4 bits, le reste en 8 bits.

    pip install onnx numpy
    python3 voix_ia.py modele.safetensors zac.safetensors dossier_de_sortie

pas.onnx   un pas du modèle de langue : un jeton de texte, une voix ou une trame de 10 codes ; l'état sort et rentre
tete.onnx  les probabilités de la trame suivante
son.onnx   des trames de codes vers le son (44 160 Hz)

Chaque graphe a ses poids à côté, dans le .bin du même nom.
"""
import json, os, struct, sys
import numpy as np, onnx
from onnx import TensorProto as TP, helper as H

HID, AUDIO, BOOKS, HEADS = 1024, 4098, 10, 4


class Weights:
    """Lit un fichier safetensors, demi-précision « bfloat16 » comprise."""
    def __init__(self, path):
        with open(path, 'rb') as f:
            n = struct.unpack('<Q', f.read(8))[0]
            self.head = json.loads(f.read(n))
        self.data = np.memmap(path, np.uint8, 'r', offset=8 + n)

    def __call__(self, name):
        h = self.head[name]; a, b = h['data_offsets']; raw = self.data[a:b]
        if h['dtype'] == 'BF16':
            x = (raw.view(np.uint16).astype(np.uint32) << 16).view(np.float32)
        else:
            x = raw.view({'F32': np.float32, 'F16': np.float16}[h['dtype']]).astype(np.float32)
        return x.reshape(h['shape'])


class Graph:
    def __init__(self, name):
        self.name, self.nodes, self.inits, self.n = name, [], [], 0

    def const(self, x, dtype=None):
        x = np.asarray(x, dtype or (np.float32 if np.asarray(x).dtype.kind == 'f' else np.int64))
        self.n += 1; k = f'c{self.n}'
        self.inits.append(H.make_tensor(k, H.np_dtype_to_tensor_dtype(x.dtype), x.shape, x.tobytes(), raw=True))
        return k

    def __call__(self, op, *args, out=1, domain='', **attrs):
        self.n += 1
        outs = [f'v{self.n}_{i}' for i in range(out)]
        args = [a if isinstance(a, str) else self.const(a) for a in args]
        self.nodes.append(H.make_node(op, args, outs, domain=domain, name=f'{op}_{self.n}', **attrs))
        return outs[0] if out == 1 else outs

    def linear(self, x, w, bias=None, bits=8, block=32):
        """x · wᵀ, poids [sortie, entrée] en 8 ou 4 bits."""
        n, k = w.shape
        if k % block: raise ValueError((n, k))
        b = w.reshape(n, k // block, block)
        q, s = quantize(b, bits)
        if bits == 4: q = q[..., 0::2] | (q[..., 1::2] << 4)
        y = self('MatMulNBits', x, self.const(q, np.uint8), self.const(s.reshape(-1)), domain='com.microsoft', K=k, N=n, bits=bits, block_size=block, accuracy_level=4)
        return y if bias is None else self('Add', y, bias)

    def rows(self, w, index):
        """Lignes d'une table, rangée en 8 bits."""
        s = np.maximum(np.abs(w).max(1, keepdims=True), 1e-12) / 127
        q = np.clip(np.rint(w / s), -127, 127).astype(np.int8)
        return self('Mul', self('Cast', self('Gather', self.const(q, np.int8), index, axis=0), to=TP.FLOAT), self('Gather', self.const(s), index, axis=0))

    def experts(self, x, best, share, w1, w2, block=32):
        """Les deux experts choisis (`best`), pondérés par `share`. Matrices en 4 bits, [experts, sortie, entrée].

        `QMoE` ferait tout cela, mais n'a de version rapide que pour les processeurs AVX-512. Ici, des produits de
        matrices entiers, rapides partout : les poids sont rangés deux par octet, moitié basse et moitié haute de
        chaque bloc, ce qui évite de les remettre en ordre.
        """
        def apply(x, w):  # x : [1 ou 2, 1, entrée] -> [2, 1, sortie]
            e, n, k = w.shape
            q, s = quantize(w.reshape(e, n, k // block, block), 4)
            q = q.transpose(0, 2, 3, 1)  # [experts, blocs, 32, sortie]
            half = block // 2
            q = self('Gather', self.const(q[:, :, :half] | (q[:, :, half:] << 4), np.uint8), best, axis=0)
            s = self('Cast', self('Gather', self.const(s.transpose(0, 2, 1)[:, :, None], np.float16), best, axis=0), to=TP.FLOAT)
            low = self('BitwiseAnd', q, self.const(np.uint8(15), np.uint8))
            a, scale, zero = self('DynamicQuantizeLinear', x, out=3)
            a = self('Reshape', a, [-1, k // block, 2, half])
            # Décaler les bits est lent. Or octet = basse + 16 × haute, donc (haute - 8) = ((octet - 136) - (basse - 8)) / 16.
            p1, p2 = self('Split', self('Cast', self('MatMulInteger', a, low, zero, self.const(np.uint8(8), np.uint8)), to=TP.FLOAT), out=2, axis=2, num_outputs=2)
            whole = self('MatMulInteger', self('Slice', a, [1], [2], [2]), q, zero, self.const(np.uint8(136), np.uint8))
            y = self('Add', p1, self('Mul', self('Sub', self('Cast', whole, to=TP.FLOAT), p2), np.float32(1 / 16)))
            y = self('ReduceSum', self('Mul', y, s), [1], keepdims=0)
            return self('Mul', y, scale)
        gate, up = self('Split', apply(x, w1), out=2, axis=-1, num_outputs=2)
        return self('ReduceSum', self('Mul', apply(self('Mul', silu(self, gate), up), w2), share), [0], keepdims=0)

    def save(self, path, inputs, outputs):
        """Le graphe dans .onnx, les gros poids dans .bin : le téléphone les lit sur place, sans les copier en mémoire."""
        data = os.path.splitext(path)[0] + '.bin'
        with open(data, 'wb') as f:
            for t in self.inits:
                if len(t.raw_data) < 4096: continue
                f.write(b'\0' * (-f.tell() % 4096)); at, size = f.tell(), len(t.raw_data)
                f.write(t.raw_data); t.ClearField('raw_data'); t.data_location = TP.EXTERNAL
                for k, v in (('location', os.path.basename(data)), ('offset', at), ('length', size)): t.external_data.add(key=k, value=str(v))
        g = H.make_graph(self.nodes, self.name, inputs, outputs, self.inits)
        m = H.make_model(g, opset_imports=[H.make_opsetid('', 21), H.make_opsetid('com.microsoft', 1)], ir_version=10)
        m.metadata_props.add(key='source', value='Zyphra ZONOS3-Mini et ZAC-1, Apache-2.0, convertis et quantifiés pour Conteur')
        onnx.save(m, path)
        print(path, os.path.getsize(path), 'octets, poids', round(os.path.getsize(data) / 1e6), 'Mo', flush=True)


def quantize(b, bits):
    """Par blocs, symétrique, stocké non signé. En 4 bits comme le « Q4_0 » d'origine : l'extrême tombe sur -8."""
    half = 1 << (bits - 1)
    if bits == 4:
        i = np.abs(b).argmax(-1)[..., None]; top = np.take_along_axis(b, i, -1); s = top / -half
    else:
        s = np.abs(b).max(-1, keepdims=True) / (half - 1)
    s = np.where(np.abs(s) < 1e-20, 1e-20, s).astype(np.float32)
    return np.clip(np.rint(b / s) + half, 0, 2 * half - 1).astype(np.uint8), s[..., 0]


def value(name, dtype, shape): return H.make_tensor_value_info(name, dtype, shape)


def softplus(g, x): return g('Softplus', x)


def rms(g, x, eps, w=None):
    y = g('Div', x, g('Sqrt', g('Add', g('ReduceMean', g('Mul', x, x), [-1], keepdims=1), np.float32(eps))))
    return y if w is None else g('Mul', y, w)


def silu(g, x): return g('Mul', x, g('Sigmoid', x))


def step(W, path):
    g = Graph('pas'); L = 'model.layers.%d.'
    # L'entrée : un jeton, une voix ou une trame. `sorte` vaut 0, 1 ou 2.
    token = g.rows(W('model.embed_tokens.weight'), 'jeton')
    voice = g('Add', g('MatMul', 'voix', W('model.speaker_proj.weight').T), W('model.speaker_proj.bias'))
    frame = g('ReduceSum', g.rows(W('model.embed_audio_tokens.embed_audio_tokens.weight'), g('Add', 'trame', np.arange(BOOKS) * AUDIO)), [0], keepdims=1)
    x = g('Gather', g('Concat', token, voice, frame, axis=0), 'sorte', axis=0)
    sources = rms(g, x, 1e-5)
    query = W('model.depth_queries')

    def mix(k):
        """Moyenne pondérée des sorties de toutes les couches précédentes."""
        p = g('Softmax', g('MatMul', rms(g, sources, 1e-5), query[k][:, None]), axis=0)
        return g('ReduceSum', g('Mul', sources, p), [0], keepdims=1)

    conv, mem, keys, vals = [], [], [], []
    pos = g('Cast', 'position', to=TP.FLOAT)
    for i in range(11):
        l = L % i
        h = rms(g, mix(2 * i), 1e-5, W(l + 'input_layernorm.weight'))
        if i in (3, 7):
            a = l + 'self_attn.'; k = len(keys)
            # Rangés pour une rotation par paires voisines ; ici on tourne la première moitié avec la seconde.
            order = lambda w: w.reshape(-1, 16, 2, HID).transpose(0, 2, 1, 3).reshape(w.shape)
            q = rms(g, g('Reshape', g.linear(h, order(W(a + 'q_proj.weight'))), [16, 1, 32]), 1e-6)
            key = rms(g, g('Reshape', g.linear(h, order(W(a + 'k_proj.weight'))), [4, 1, 32]), 1e-6)
            v = g('Reshape', g.linear(h, W(a + 'v_proj.weight')), [4, 1, 32])
            f = g('Mul', pos, 1e4 ** (-np.arange(0, 32, 2, np.float32) / 32)); f = g('Concat', f, f, axis=-1)
            cos, sin = g('Cos', f), g('Sin', f)
            def turn(t):
                p, r = g('Split', t, out=2, axis=-1, num_outputs=2)
                return g('Add', g('Mul', t, cos), g('Mul', g('Concat', g('Neg', r), p, axis=-1), sin))
            q = turn(g('Mul', q, np.abs(W(a + 'temperature'))[:, None, None])); key = turn(key)
            key = g('Concat', g('Gather', 'cles', np.int64(k), axis=0), key, axis=1); keys.append(key)
            v = g('Concat', g('Gather', 'valeurs', np.int64(k), axis=0), v, axis=1); vals.append(v)
            p = g('Softmax', g('Mul', g('MatMul', g('Reshape', q, [4, 4, 32]), g('Transpose', key, perm=[0, 2, 1])), np.float32(32 ** -.5)), axis=-1)
            o = g('Reshape', g('MatMul', p, v), [16, 32])
            gate = g('Sigmoid', g('Reshape', g('MatMul', h, W(a + 'g_proj.weight').T), [16, 1]))
            y = g.linear(g('Reshape', g('Mul', o, gate), [1, 512]), W(a + 'o_proj.weight'))
        else:
            a = l + 'linear_attn.'; k = len(conv)
            t = g('Reshape', g.linear(h, W(a + 'in_proj_qkv.weight')), [1536, 1])
            t = g('Concat', g('Gather', 'conv', np.int64(k), axis=0), t, axis=1)
            conv.append(g('Slice', t, [1], [4], [1]))
            t = silu(g, g('ReduceSum', g('Mul', t, W(a + 'conv1d.weight')[:, 0]), [1], keepdims=0))
            q, key, v = g('Split', g('Reshape', t, [3, HEADS, 128]), out=3, axis=0, num_outputs=3)
            q, key, v = [g('Reshape', z, [HEADS, 1, 128]) for z in (q, key, v)]
            unit = lambda z: g('Div', z, g('Sqrt', g('Add', g('ReduceSum', g('Mul', z, z), [-1], keepdims=1), np.float32(1e-6))))
            q, key = g('Mul', unit(q), np.float32(128 ** -.5)), unit(key)
            beta = g('Reshape', g('Sigmoid', g('MatMul', h, W(a + 'in_proj_b.weight').T)), [HEADS, 1, 1])
            fade = g('Mul', softplus(g, g('Add', g('MatMul', h, W(a + 'in_proj_a.weight').T), W(a + 'dt_bias'))), -np.exp(W(a + 'A_log')))
            s = g('Mul', g('Gather', 'memoire', np.int64(k), axis=0), g('Reshape', g('Exp', fade), [HEADS, 1, 1]))
            delta = g('Mul', g('Sub', v, g('MatMul', key, s)), beta)
            s = g('Add', s, g('MatMul', g('Transpose', key, perm=[0, 2, 1]), delta)); mem.append(s)
            o = g('Reshape', g('MatMul', q, s), [HEADS, 128])
            z = g('Reshape', g.linear(h, W(a + 'in_proj_z.weight')), [HEADS, 128])
            y = g.linear(g('Reshape', g('Mul', rms(g, o, 1e-5, W(a + 'norm.weight')), silu(g, z)), [1, 512]), W(a + 'out_proj.weight'))
        sources = g('Concat', sources, y, axis=0)
        h = rms(g, mix(2 * i + 1), 1e-5, W(l + 'post_attention_layernorm.weight'))
        m = l + 'mlp.'
        if i == 0:
            y = g.linear(g('Mul', silu(g, g.linear(h, W(m + 'gate_proj.weight'))), g.linear(h, W(m + 'up_proj.weight'))), W(m + 'down_proj.weight'))
        else:
            r = g('MatMul', rms(g, h, 1e-5, W(m + 'gate.norm.weight')), W(m + 'gate.weight').T)
            _, best = g('TopK', g('Sub', r, W(m + 'gate.balancing_biases')), [2], out=2, axis=-1)
            share = g('Reshape', g('Softmax', g('GatherElements', r, best, axis=-1), axis=-1), [2, 1, 1])
            y = g.experts(g.linear(h, W(m + 'fc1_latent_proj.weight')), g('Reshape', best, [2]), share, W(m + 'experts.gate_up_proj'), W(m + 'experts.down_proj'))
            y = g.linear(y, W(m + 'fc2_latent_proj.weight'))
        sources = g('Concat', sources, y, axis=0)
    def out(op, name, *a, **k): g.nodes.append(H.make_node(op, list(a), [name], **k))
    out('Identity', 'etat', rms(g, mix(22), 1e-5, W('model.norm.weight')))
    for name, xs in (('conv2', conv), ('memoire2', mem), ('cles2', keys), ('valeurs2', vals)):
        out('Concat', name, *[g('Unsqueeze', t, [0]) for t in xs], axis=0)
    F, I = TP.FLOAT, TP.INT64
    g.save(path, [value('sorte', I, [1]), value('jeton', I, [1]), value('voix', F, [1, 192]), value('trame', I, [BOOKS]), value('position', I, [1]),
                  value('conv', F, [9, 1536, 3]), value('memoire', F, [9, HEADS, 128, 128]), value('cles', F, [2, 4, 't', 32]), value('valeurs', F, [2, 4, 't', 32])],
           [value('etat', F, [1, HID]), value('conv2', F, [9, 1536, 3]), value('memoire2', F, [9, HEADS, 128, 128]), value('cles2', F, [2, 4, 'u', 32]), value('valeurs2', F, [2, 4, 'u', 32])])


def head(W, path):
    g = Graph('tete')
    y = g('Mul', g('Tanh', g('Mul', g('Reshape', g.linear('etat', W('lm_head.weight')), [BOOKS, AUDIO]), np.float32(1 / 15))), np.float32(15))
    g.nodes.append(H.make_node('Identity', [y], ['scores']))
    g.save(path, [value('etat', TP.FLOAT, [1, HID])], [value('scores', TP.FLOAT, [BOOKS, AUDIO])])


def sound(W, path, bits=8):
    g = Graph('son'); Q = 'quantizer.'; lin = lambda x, w, b=None: g.linear(x, w, b, bits=bits)
    norm = lambda x, n, eps: g('LayerNormalization', x, W(n + '.weight'), W(n + '.bias'), axis=-1, epsilon=eps)

    def convnext(x, n):  # x : [1, canaux, temps]
        w = W(n + 'dwconv.conv.weight')
        y = g('Conv', x, w, W(n + 'dwconv.conv.bias'), group=w.shape[0], pads=[6, 0])
        y = norm(g('Transpose', y, perm=[0, 2, 1]), n + 'norm', 1e-6)
        y = lin(g('Gelu', lin(y, W(n + 'pwconv1.weight'), W(n + 'pwconv1.bias'))), W(n + 'pwconv2.weight'), W(n + 'pwconv2.bias'))
        return g('Add', x, g('Transpose', y, perm=[0, 2, 1]))

    def book(n, k):  # -> [temps, canaux]
        w = W(n + 'codebook.weight') @ W(n + 'out_proj.weight')[:, :, 0].T + W(n + 'out_proj.bias')
        return g.rows(w, g('Gather', 'codes', np.int64(k), axis=1))

    x = g('Transpose', g('Unsqueeze', book(Q + 'semantic_quantizer.', 0), [0]), perm=[0, 2, 1])
    for i in range(4): x = convnext(x, f'{Q}semantic_head.layers.{i}.')
    x = lin(g('Transpose', x, perm=[0, 2, 1]), W(Q + 'semantic_head.out_proj.weight')[:, :, 0], W(Q + 'semantic_head.out_proj.bias'))
    for i in range(9): x = g('Add', x, book(f'{Q}acoustic_quantizer.quantizers.{i}.', i + 1))
    x = g('Squeeze', x, [0])  # [temps, 1024]

    for s, (dim, win) in enumerate(((1280, 150), (768, 300), (768, 480), (768, 480), (768, 480))):
        n = f'decoder.stages.{s}.'; heads = dim // 64
        x = lin(x, W(n + 'input_proj.weight'))
        # Attention limitée aux `win` dernières trames : par blocs de `win`, chacun regarde le précédent et lui-même.
        time = g('Gather', g('Shape', x), [0], axis=0)
        pad = g('Mod', g('Sub', [win], g('Mod', time, [win])), [win])
        x = g('Pad', x, g('Concat', [0, 0], pad, [0], axis=0))
        i, j = np.arange(win)[:, None] + win, np.arange(2 * win)[None]
        near = np.where((i >= j) & (i - j < win), 0, -1e9).astype(np.float32)
        first = near + np.where(j < win, -1e9, 0).astype(np.float32)
        blocks = g('Div', g('Add', time, pad), [win])
        mask = g('Concat', first[None, None], g('Expand', near[None, None], g('Concat', g('Sub', blocks, [1]), [1, win, 2 * win], axis=0)), axis=0)
        f = np.arange(2 * win, dtype=np.float32)[:, None] * 1e4 ** (-np.arange(0, 64, 2, np.float32) / 64); f = np.concatenate([f, f], -1)
        def turn(t, part):
            p, r = g('Split', t, out=2, axis=-1, num_outputs=2)
            return g('Add', g('Mul', t, np.cos(f[part])), g('Mul', g('Concat', g('Neg', r), p, axis=-1), np.sin(f[part])))
        def pairs(t):  # [blocs, têtes, win, 64] -> [blocs, têtes, 2 win, 64]
            before = g('Slice', g('Pad', t, [1, 0, 0, 0, 0, 0, 0, 0]), [0], [-1], [0])
            return g('Concat', before, t, axis=2)
        for k in range(2):
            l = f'{n}layers.{k}.'; a = l + 'self_attn.'
            h = norm(x, l + 'input_layernorm', 1e-5)
            q, key, v = [g('Transpose', g('Reshape', lin(h, W(f'{a}{c}_proj.weight')), [-1, win, heads, 64]), perm=[0, 2, 1, 3]) for c in 'qkv']
            q, key, v = turn(q, slice(win, None)), turn(pairs(key), slice(None)), pairs(v)
            p = g('Softmax', g('Add', g('Mul', g('MatMul', q, g('Transpose', key, perm=[0, 1, 3, 2])), np.float32(1 / 8)), mask), axis=-1)
            o = g('Reshape', g('Transpose', g('MatMul', p, v), perm=[0, 2, 1, 3]), [-1, dim])
            x = g('Add', x, g('Mul', lin(o, W(a + 'o_proj.weight')), W(l + 'self_attn_layer_scale.scale')))
            h = norm(x, l + 'post_attention_layernorm', 1e-5)
            x = g('Add', x, g('Mul', lin(g('Gelu', lin(h, W(l + 'mlp.fc1.weight'))), W(l + 'mlp.fc2.weight')), W(l + 'mlp_layer_scale.scale')))
        x = g('Slice', x, [0], time, [0])
        if s < 4: x = g('Reshape', lin(x, W(n + 'output_proj.weight')), [-1, dim // 2])

    n = 'decoder.head.'
    x = g('Unsqueeze', g('Transpose', x, perm=[1, 0]), [0])
    for i in range(8): x = convnext(x, f'{n}layers.{i}.')
    x = norm(g('Transpose', x, perm=[0, 2, 1]), n + 'norm', 1e-6)
    hop, tracks = 184, []
    length = g('Mul', g('Gather', g('Shape', x), [1], axis=0), [hop])
    for b, size in enumerate((736, 2208)):
        half = size // 2 + 1
        y = g('Add', g('MatMul', x, W(f'{n}branches.{b}.linear.weight').T), W(f'{n}branches.{b}.linear.bias'))
        mag, phase = g('Split', y, out=2, axis=-1, num_outputs=2)
        mag = g('Exp', g('Min', mag, np.float32(np.log(1e2))))
        y = g('Transpose', g('Concat', g('Mul', mag, g('Cos', phase)), g('Mul', mag, g('Sin', phase)), axis=-1), perm=[0, 2, 1])
        # Transformée de Fourier inverse, fenêtre et recouvrement en une seule convolution transposée.
        window = .5 - .5 * np.cos(2 * np.pi * np.arange(size) / size)
        angle = 2 * np.pi * np.arange(half)[:, None] * np.arange(size)[None] / size
        twice = np.full((half, 1), 2.); twice[0] = twice[-1] = 1
        sine = -np.sin(angle) * twice; sine[0] = sine[-1] = 0
        basis = (np.concatenate([np.cos(angle) * twice, sine]) * window / size).astype(np.float32)
        y = g('ConvTranspose', y, basis[:, None], strides=[hop])
        ones = g('Expand', np.ones((1, 1, 1), np.float32), g('Concat', [1, 1], g('Div', length, [hop]), axis=0))
        env = g('ConvTranspose', ones, (window ** 2).astype(np.float32)[None, None], strides=[hop])
        cut = lambda t: g('Slice', t, [size // 2], g('Add', length, [size // 2]), [2])
        tracks.append(g('Div', cut(y), g('Max', cut(env), np.float32(1e-11))))
    y = g('Conv', g('Concat', *tracks, axis=1), W(n + 'mixer.weight'), pads=[63, 63])
    g.nodes.append(H.make_node('Reshape', [y, g.const([-1])], ['son']))
    g.save(path, [value('codes', TP.INT64, ['trames', BOOKS])], [value('son', TP.FLOAT, ['echantillons'])])


if __name__ == '__main__':
    lm, zac, to = Weights(sys.argv[1]), Weights(sys.argv[2]), sys.argv[3]
    os.makedirs(to, exist_ok=True)
    head(lm, f'{to}/tete.onnx'); sound(zac, f'{to}/son.onnx'); step(lm, f'{to}/pas.onnx')
