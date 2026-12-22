# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import json,re
n=lambda s:re.sub(r'[^a-zà-ù0-9]','',s.lower())
C={x['id']:x for x in json.load(open('/tmp/exp/g/cases.json'))}
A={}
for f in '123':
    for l in open(f'/tmp/exp/g/o{f}.jsonl'): j=json.loads(l); A[j['key']]=j
NAMES="Claude, AiutaMi, LjL-Droid, F-Droid, TrasportaMi, Valetudo, Euclido, Gemma, Parakeet, InTime, CheckLater, Keyfob, WakeBridge, Loop Habits".split(', ')
for v in 'ABCDEF':
    hit=tot=0; miss=[]; wrong=[]; secs=0
    for i,c in C.items():
        a=A[f'{v}/{i}']; secs+=a['s']; t=c['text']
        if v in 'DEF':
            out=t
            for l in a['answer'].splitlines():
                if '=>' in l:
                    x,y=[p.strip() for p in l.split('=>',1)]
                    if y in NAMES+['Inner Speech','Alta Valcamonica'] and x in out: out=out.replace(x,y)
        else: out=a['answer'].split('NOTE:',1)[-1].strip()
        for w in c['names']:
            tot+=1; ok=(w in out); hit+=ok
            if not ok: miss.append(f'{i}:{w}')
        for w in NAMES:
            if w in out and w not in c['names'] and w not in t: wrong.append(f'{i}:{w}')
    print(v,f'names {hit}/{tot}, wrongly put in {len(wrong)}, {secs/len(C):.1f} s/note','missed',miss,'wrong',wrong)
