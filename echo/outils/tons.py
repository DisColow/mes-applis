"""Fabrique tons.bin, livré dans l'appli : les directions de Zyphra (steer.gguf, Apache 2.0) dont Écho se sert.

    pip install gguf numpy onnx
    python3 tons.py steer.gguf pas.onnx dossier_assets

Écrit aussi pas-ton.onnx : le graphe de pas.onnx avec une entrée de plus, « elan », ajoutée à la sortie de l'attention
de la couche 9. Les poids (pas.bin) ne changent pas et ne sont donc pas retéléchargés.
"""
import sys
import numpy as np, onnx
from gguf import GGUFReader

# Dans l'ordre attendu par Tone.kt : d'abord celles du modèle (1024 nombres), puis celles de l'empreinte (192).
INNER = ['emotions.happy', 'emotions.sad', 'emotions.angry', 'emotions.serene', 'emotions.surprised', 'delivery.whisper']
VOICE = ['pitch.pitch', 'pitch.pitch_range', 'texture.soft']


def with_push(path, to):
    m = onnx.load(path, load_external_data=False); g = m.graph
    # La file des sorties de couches : l'entrée, puis attention et calcul de chaque couche. L'attention de la couche 9 est la 19e.
    chain = []
    for n in g.node:
        joins = n.op_type == 'Concat' and len(n.input) == 2 and [a.i for a in n.attribute if a.name == 'axis'] == [0]
        if joins and (not chain or n.input[0] == chain[-1].output[0]): chain.append(n)
    assert len(chain) == 22
    at = chain[18]; i = list(g.node).index(at)
    g.node.insert(i, onnx.helper.make_node('Add', [at.input[1], 'elan'], ['pousse'], name='Pousse'))
    g.node[i + 1].input[1] = 'pousse'
    g.input.append(onnx.helper.make_tensor_value_info('elan', onnx.TensorProto.FLOAT, [1, 1024]))
    onnx.save(m, to)


if __name__ == '__main__':
    r = GGUFReader(sys.argv[1]); ids = r.fields['zonos3_steer.direction.ids'].contents()
    get = lambda name: np.array(r.tensors[ids.index(name)].data, '<f4').reshape(-1)
    np.concatenate([get(n) for n in INNER + VOICE]).tofile(f'{sys.argv[3]}/tons.bin')
    with_push(sys.argv[2], f'{sys.argv[3]}/pas-ton.onnx')
