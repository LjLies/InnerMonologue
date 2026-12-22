# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import json,re
n=lambda s:re.sub(r'[^a-zà-ù0-9]','',s.lower())
NAMES="Claude, AiutaMi, LjL-Droid, F-Droid, TrasportaMi, Valetudo, Euclido, Gemma, Parakeet, InTime, CheckLater, Keyfob, WakeBridge, Loop Habits, Inner Speech, Alta Valcamonica".split(', ')
A={}
for f in('oS1','oS2'):
    for l in open(f'/tmp/exp/g/{f}.jsonl'): j=json.loads(l); A[j['key'][2:]]=j
def show(tag,rows):
    h=t=0; bad=[]
    for x,o in rows:
        for w in x['names']: t+=1; h+=n(w) in n(o)
        for w in NAMES:
            if n(w) in n(o) and w not in x['names'] and n(w) not in n(x['text']): bad.append((x['id'],x['voice'],w))
    print(tag,f'{h}/{t}, wrongly put in {len(bad)}',bad)
g=json.load(open('/tmp/exp/res-greedy.json')); show('greedy',[(x,x['text']) for x in g])
rows=[]
for x in g:
    o=x['text']; k=f"{x['id']}/{x['voice']}"
    if k not in A: print('missing',k); continue
    for l in A[k]['answer'].splitlines():
        if '=>' in l:
            a,b=[s.strip() for s in l.split('=>',1)]
            if b in NAMES and a in o: o=o.replace(a,b)
    rows.append((x,o))
show('gemma pairs',rows)
for c in('beam:0:0','beam:1.5:0','beam:1.5:0.5','beam:2.5:0','beam:2.5:0.5','beam:4:0.5','beam:5:0','beam:6:0.5'):
    r=json.load(open(f'/tmp/exp/res-{c}.json')); out=[]
    for a,b in zip(g,r): out.append((dict(a),b['text']))
    show(c,out)
