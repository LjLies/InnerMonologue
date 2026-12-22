# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Long clips (a voice's plain and named notes, joined): words dropped with hint words on? long.py"""
import sherpa_onnx, soundfile as sf, numpy as np, json, difflib, re, sys
exec(open('/tmp/exp/asr.py').read().split("cfg=sys.argv[1]")[0]); D='/tmp/exp/m/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/'
man=json.load(open('/tmp/exp/wav/manifest.json'))
open('/tmp/exp/hot-long.txt','w').write('\n'.join(WORDS)+'\n')
def rec(score):
    k=dict(encoder=D+'encoder.int8.onnx',decoder=D+'decoder.int8.onnx',joiner=D+'joiner.int8.onnx',tokens=D+'tokens.txt',num_threads=2,model_type='nemo_transducer')
    if score: k.update(decoding_method='modified_beam_search',max_active_paths=4,hotwords_file='/tmp/exp/hot-long.txt',hotwords_score=score,modeling_unit='bpe',bpe_vocab=D+'bpe.vocab')
    return sherpa_onnx.OfflineRecognizer.from_transducer(**k)
clips=[]
for v in ('lessac','ryan-m','l2s0','l2s5'):
    ms=[m for m in man if m['voice']==v]
    for part in (ms[:7],ms[6:]):
        a=[];
        for m in part: x,sr=sf.read(m['wav'],dtype='float32'); a+= [x,np.zeros(int(sr*.4),'float32')]
        clips.append((v,np.concatenate(a),sr))
W=lambda t:re.findall(r"[\w']+",t.lower()); out={}
for score,lr in ((0,0),(5,0),(5,.5)):
    r=rec(score); T=[]
    for v,a,sr in clips:
        s=r.create_stream()
        if lr: s.set_option('length_reward',str(lr))
        s.accept_waveform(sr,a); r.decode_stream(s); T.append(s.result.text)
    out[f'{score}/{lr}']=T
    if score:
        for (v,a,sr),g,t in zip(clips,out['0/0'],T):
            d=[' '.join(W(g)[i:j]) for op,i,j,k,l in difflib.SequenceMatcher(None,W(g),W(t),autojunk=False).get_opcodes() if op=='delete' or (op=='replace' and j-i>l-k+2)]
            print(score,lr,v,f'{len(a)/sr:.0f}s words {len(W(g))}->{len(W(t))} dropped:',d)
json.dump(out,open('/tmp/exp/res-long.json','w'),indent=1)
