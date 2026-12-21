import json,sys,collections
sys.path.insert(0,'/tmp/exp')
exec(open('/tmp/exp/stage.py').read().split("if sys.argv[1] == '2':")[0].replace("sys.argv[1]","'x'"))
from lib.score import score
def twins(a):
    rem=[x[1].strip().lower() for x in a if x[0]=='R' and x[1].strip()]
    return [x for x in a if not (x[0]=='T' and any(r==x[1].strip().lower() or r in x[1].strip().lower() or x[1].strip().lower() in r for r in rem))]
keys=collections.Counter(k.split('|')[0] for k in out)
print(keys)
for v in ['plain','E2','S4']:
    a0=collections.Counter(); a1=collections.Counter(); ch=[]
    for i,c in cases.items():
        k=f'{v}|{i}'
        if k not in out: continue
        keep = True if v=='S4' else (c.get('R',0)>0)
        a=acts(out[k], c['note'], keep); b=twins(a)
        s0=score(c,a); s1=score(c,b)
        for kk in s0: a0[kk]+=int(s0[kk]); a1[kk]+=int(s1[kk])
        if a!=b: ch.append((i, s0['exact'], s1['exact'], [x[1] for x in a if x not in b]))
    print(v, 'exact',a0['exact'],'->',a1['exact'],'todo',a0['todo'],'->',a1['todo'],'extra',a0['extra'],'->',a1['extra'])
    for x in ch: print('   ',x)
