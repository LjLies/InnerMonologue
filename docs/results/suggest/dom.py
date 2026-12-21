import json,sys,collections
sys.path.insert(0,'/tmp/exp')
exec(open('/tmp/exp/stage.py').read().split("if sys.argv[1] == '2':")[0].replace("sys.argv[1]","'x'"))
from lib.score import score
o8={json.loads(l)['key']:json.loads(l)['answer'] for l in open('/tmp/exp/out8.jsonl')}
for k in sorted(k for k in o8 if '|d0' in k): print(k,'::',o8[k].replace('\n',' // '))
tot={'plain':collections.Counter(),'DOM':collections.Counter()}; diff=[]
for i,c in cases.items():
    if f'DOM|{i}' not in o8: continue
    keep=c.get('R',0)>0
    for v,ans in (('plain',out[f'plain|{i}']),('DOM',o8[f'DOM|{i}'])):
        s=score(c,acts(ans,c['note'],keep))
        for kk in s: tot[v][kk]+=int(s[kk])
    if out[f'plain|{i}']!=o8[f'DOM|{i}']:
        s0=score(c,acts(out[f'plain|{i}'],c['note'],keep));s1=score(c,acts(o8[f'DOM|{i}'],c['note'],keep))
        if s0['exact']!=s1['exact'] or s0['time']!=s1['time']: diff.append((i,s0['exact'],s1['exact'],s0['time'],s1['time']))
n=sum(1 for i in cases if f'DOM|{i}' in o8)
for v in tot: print(v,n,'exact',tot[v]['exact'],'time',tot[v]['time'],'/',tot[v]['time_exp'],'extra',tot[v]['extra'])
print('changed answers',sum(1 for i in cases if f'DOM|{i}' in o8 and out[f'plain|{i}']!=o8[f'DOM|{i}']))
for d in diff: print(d)
