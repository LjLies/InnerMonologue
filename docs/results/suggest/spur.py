import json,sys,collections
sys.path.insert(0,'/tmp/exp')
exec(open('/tmp/exp/stage.py').read().split("if sys.argv[1] == '2':")[0].replace("sys.argv[1]","'x'"))
from lib.score import match
def spurious(i, key, keep, extra_r=()):
    c=cases[i]; a=acts(out[f'{key}|{i}'], c['note'], keep)
    lab_r=c['reminders']+list(extra_r); lab_t=c['todos']+c.get('st',[])
    rems=[x for x in a if x[0]=='R']; used=set(); res=[]
    for x in rems:
        if any(match(r['contains'], x[1]) for r in lab_r): continue
        kind='todo' if any(match(t, x[1]) for t in lab_t) else 'none'
        res.append((kind, x[1], x[2]))
    return res
for name, grp, key, keep in [('0/0 suggest S4','suggest','S4',True),('expand E2','expand','E2',None)]:
    tot=collections.Counter(); ex=[]
    for i in groups[grp]:
        c=cases[i]
        k = keep if keep is not None else c['R']>0
        for kind,t,w in spurious(i,key,k,c.get('sr',[])):
            tot[kind]+=1; ex.append((i,kind,t,w,c['note'][:90]))
    print(name, len(groups[grp]), dict(tot))
    for e in ex: print('   ',e)
