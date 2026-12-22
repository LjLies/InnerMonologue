# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Parakeet v3 int8 with and without hint words: asr.py CONFIG   (greedy | beam:SCORE:LENGTH_REWARD[:short])"""
import sherpa_onnx, soundfile as sf, json, sys, time, re
WORDS="Claude AiutaMi LjL-Droid F-Droid TrasportaMi Valetudo Euclido Gemma Parakeet InTime CheckLater Keyfob WakeBridge".split()+["Loop Habits","Inner Speech","Alta Valcamonica"]
cfg=sys.argv[1]; D='/tmp/exp/m/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/'
k=dict(encoder=D+'encoder.int8.onnx',decoder=D+'decoder.int8.onnx',joiner=D+'joiner.int8.onnx',tokens=D+'tokens.txt',num_threads=2,model_type='nemo_transducer')
lr=0
if cfg!='greedy':
    _,score,lr=cfg.split(':'); k.update(decoding_method='modified_beam_search',max_active_paths=4)
    if float(score)>0:
        open(f'/tmp/exp/hot-{cfg}.txt','w').write('\n'.join(WORDS)+'\n')
        k.update(hotwords_file=f'/tmp/exp/hot-{cfg}.txt',hotwords_score=float(score),modeling_unit='bpe',bpe_vocab=D+'bpe.vocab')
r=sherpa_onnx.OfflineRecognizer.from_transducer(**k)
man=json.load(open('/tmp/exp/wav/manifest.json')); res=[]; t0=time.time()
for m in man:
    a,sr=sf.read(m['wav'],dtype='float32'); s=r.create_stream()
    if float(lr): s.set_option('length_reward',str(lr))
    s.accept_waveform(sr,a); r.decode_stream(s); res.append(dict(id=m['id'],voice=m['voice'],names=m['names'],it=m['it'],text=s.result.text))
el=time.time()-t0
json.dump(res,open(f'/tmp/exp/res-{cfg}.json','w'),ensure_ascii=False,indent=1)
hit=sum(n in x['text'] for x in res for n in x['names']); tot=sum(len(x['names']) for x in res)
print(f'{cfg}: names {hit}/{tot}, decode {el:.0f}s')
