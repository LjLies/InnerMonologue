import json,sys,collections
sys.path.insert(0,'/tmp/exp')
exec(open('stage.py').read().split("if sys.argv[1] == '2':")[0].replace("sys.argv[1]","'x'"))
from datetime import datetime
def sugg_score(i, ans, keep):
    c=cases[i]; a=acts(ans, c['note'], keep)
    lab_r=c['reminders']+c.get('sr',[]); lab_t=c['todos']+c.get('st',[])
    s=score(dict(todos=lab_t,reminders=lab_r), a)
    return a,s
print("== 0/0 notes (suggestions):", len(groups['suggest']))
for name,keep in (('plain (main)',False),('plain, reminders kept',True),('S1',True),('S2',True),('S3',True),('S4',True)):
    key = 'plain' if name.startswith('plain') else name
    tot=collections.Counter(); notes_with=0; bad_notes=0; rem_ok=0; rem_time=0
    for i in groups['suggest']:
        a,s=sugg_score(i,out[f'{key}|{i}'],keep)
        want = s['rem_exp']+s['todo_exp']
        for k,v in s.items(): tot[k]+=int(v)
        if a: notes_with+=1
        if want==0 and a: bad_notes+=1
    print(f"{name:24} wanted rem {tot['rem']}/{tot['rem_exp']} (time {tot['time']}/{tot['time_exp']}) todo {tot['todo']}/{tot['todo_exp']} | extra items {tot['extra']} | nothing-notes given something {bad_notes} | exact {tot['exact']}/{len(groups['suggest'])}")
print("\n== look again notes:", len(groups['expand']))
for name in ('plain','E0','E1','E2'):
    tot=collections.Counter()
    for i in groups['expand']:
        c=cases[i]; a=acts(out[f'{name}|{i}'], c['note'], c['R']>0 if name!='E0' else False)
        s=score(c,a)
        for k,v in s.items(): tot[k]+=int(v)
    print(f"{name:6} exact {tot['exact']}/{len(groups['expand'])} todo {tot['todo']}/{tot['todo_exp']} rem {tot['rem']}/{tot['rem_exp']} time {tot['time']}/{tot['time_exp']} extra {tot['extra']}")
if len(sys.argv)>1:
    for i in groups['suggest' if sys.argv[1]=='s' else 'expand']:
        print('\n',i,cases[i]['note'][:150])
        for n in (('plain','S2','S4') if sys.argv[1]=='s' else ('plain','E1','E2')):
            print('  ',n,':',out[f'{n}|{i}'].replace('\n',' / ')[:160])
