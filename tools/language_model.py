# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Writes app/src/main/assets/language_id.bin, the language identifier's weights, from MediaPipe's
language detector model (Google, Apache-2.0):

  https://storage.googleapis.com/mediapipe-models/language_detector/language_detector/float32/1/language_detector.tflite

The app runs that network in plain Kotlin (data/LanguageId.kt) rather than through MediaPipe, whose
Android library is 26 MB and pulls in Google's telemetry transport. Usage, with the `tflite`
package (pip install tflite numpy):

  python tools/language_model.py language_detector.tflite app/src/main/assets/language_id.bin
"""
import io
import struct
import sys
import zipfile

import numpy as np
import tflite
from flatbuffers import flexbuffers

source, target = sys.argv[1], sys.argv[2]
buf = open(source, "rb").read()
model = tflite.Model.GetRootAsModel(buf, 0)
graph = model.Subgraphs(0)


def op_name(op):
    code = model.OperatorCodes(op.OpcodeIndex())
    return code.CustomCode().decode() if code.CustomCode() else max(code.BuiltinCode(), code.DeprecatedBuiltinCode())


def tensor(index):
    t = graph.Tensors(index)
    dtype = {0: np.float32, 2: np.int32, 3: np.uint8, 9: np.int8}[t.Type()]
    data = np.frombuffer(model.Buffers(t.Buffer()).DataAsNumpy().tobytes(), dtype=dtype).reshape(t.ShapeAsNumpy())
    q = t.Quantization()
    return data, (q.ScaleAsNumpy() if q and q.ScaleLength() else None)


ops = [graph.Operators(i) for i in range(graph.OperatorsLength())]
assert op_name(ops[0]) == "NGramHash"
options = flexbuffers.Loads(bytes(ops[0].CustomOptionsAsNumpy()))
lookups = [op for op in ops if op_name(op) == "KmeansEmbeddingLookup"]
layers = [op for op in ops if op_name(op) == tflite.BuiltinOperator.FULLY_CONNECTED]
assert len(lookups) == len(options["ngram_lengths"]) and len(layers) == 3
labels = zipfile.ZipFile(io.BytesIO(buf)).read("labels.txt").decode().split()

out = io.BytesIO()
out.write(b"IMLID1\0\0")
out.write(struct.pack("<qii", options["seed"], options.get("max_splits", 128), len(lookups)))
for n, vocab, op in zip(options["ngram_lengths"], options["vocab_sizes"], lookups):
    table, _ = tensor(op.Inputs(1))
    codebook, _ = tensor(op.Inputs(2))
    assert table.shape[0] == vocab + 1
    out.write(struct.pack("<iiiii", n, vocab, table.shape[1], codebook.shape[0], codebook.shape[1]))
    out.write(table.astype(np.uint8).tobytes())
    out.write(codebook.astype("<f4").tobytes())
out.write(struct.pack("<i", len(layers)))
for op in layers:
    weights, scales = tensor(op.Inputs(1))
    bias, _ = tensor(op.Inputs(2))
    out.write(struct.pack("<ii", *weights.shape))
    out.write(weights.astype(np.int8).tobytes())
    out.write(np.broadcast_to(scales, (weights.shape[0],)).astype("<f4").tobytes())
    out.write(bias.astype("<f4").tobytes())
out.write(struct.pack("<i", len(labels)))
for label in labels:
    encoded = label.encode()
    out.write(struct.pack("<B", len(encoded)) + encoded)
open(target, "wb").write(out.getvalue())
print(f"{target}: {len(out.getvalue())} bytes, {len(labels)} labels")
