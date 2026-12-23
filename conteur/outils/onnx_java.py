#!/usr/bin/env python3
"""Prépare la passerelle Java d'ONNX Runtime (licence MIT) pour qu'elle utilise la bibliothèque déjà livrée avec sherpa-onnx.

sherpa-onnx embarque libonnxruntime.so 1.28.2, version que Microsoft n'a pas publiée pour Android. La passerelle officielle
1.28.0 a la même interface, mais Android exige le même numéro de version : on le remplace, avec son empreinte ELF.

    python3 onnx_java.py onnxruntime-android-1.28.0.aar app 1.28.2
"""
import struct, sys, zipfile, pathlib

def elf_hash(s):
    h = 0
    for c in s:
        h = (h << 4) + c; g = h & 0xF0000000
        if g: h ^= g >> 24
        h &= ~g & 0xFFFFFFFF
    return h

aar, app, new = zipfile.ZipFile(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
old = pathlib.Path(sys.argv[1]).stem.rsplit('-', 1)[1]
a, b = f'VERS_{old}'.encode(), f'VERS_{new}'.encode()
assert len(a) == len(b)
(app / 'libs').mkdir(exist_ok=True)
(app / 'libs/onnxruntime-java.jar').write_bytes(aar.read('classes.jar'))
for abi in ('arm64-v8a', 'x86_64'):
    d = aar.read(f'jni/{abi}/libonnxruntime4j_jni.so')
    for x, y in ((a + b'\0', b + b'\0'), (struct.pack('<I', elf_hash(a)), struct.pack('<I', elf_hash(b)))):
        assert d.count(x) == 1, (abi, x, d.count(x))
        d = d.replace(x, y)
    p = app / 'src/main/jniLibs' / abi; p.mkdir(parents=True, exist_ok=True)
    (p / 'libonnxruntime4j_jni.so').write_bytes(d)
