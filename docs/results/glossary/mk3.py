# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import json
A={}
C={x['id']:x for x in json.load(open('/tmp/exp/g/cases.json'))}
N={l.split(' (')[0]:l.split('(')[1].split(';')[0].rstrip(')') for l in open('/tmp/exp/mk2.py').read().split('N="""')[1].split('"""')[0].splitlines()}
open('/tmp/exp/g/verify.txt','w').write("""A voice note was transcribed by speech recognition, which sometimes writes ordinary words in place of a name it doesn't know. You get two versions of the note, which differ in one place. Decide which one the speaker meant: the one that makes sense as a whole. An ordinary sentence that makes sense with ordinary words is right as it is; a name belongs only where the note is about that thing. Answer with A or B only.""")
with open('/tmp/exp/g/V.jsonl','w') as f:
    for l in open('/tmp/exp/g/o3.jsonl'):
        j=json.loads(l); v,i=j['key'].split('/')
        if v!='F': continue
        for k,p in enumerate(j['answer'].splitlines()):
            if '=>' not in p: continue
            x,y=[s.strip() for s in p.split('=>',1)]
            if x==y or x not in C[i]['text'] or y not in N: continue
            f.write(json.dumps(dict(key=f'V/{i}/{x}/{y}',system='/tmp/exp/g/verify.txt',user=f"The name: {y} ({N[y]})\n\nA: {C[i]['text']}\n\nB: {C[i]['text'].replace(x,y)}",max=5),ensure_ascii=False)+'\n')
W="Claude, AiutaMi, LjL-Droid, F-Droid, TrasportaMi, Valetudo, Euclido, Gemma, Parakeet, InTime, CheckLater, Keyfob, WakeBridge, Loop Habits, Inner Speech, Alta Valcamonica"
g=json.load(open('/tmp/exp/res-greedy.json'))
js=[json.dumps(dict(key=f"S/{x['id']}/{x['voice']}",system='/tmp/exp/g/pairsex.txt',user=f"Names and words: {W}\n\nTranscript, in {'Italian' if x['voice']=='paola' else 'English'}:\n{x['text']}",max=80),ensure_ascii=False) for x in g]
open('/tmp/exp/g/S1.jsonl','w').write('\n'.join(js[:41])+'\n'); open('/tmp/exp/g/S2.jsonl','w').write('\n'.join(js[41:])+'\n')
