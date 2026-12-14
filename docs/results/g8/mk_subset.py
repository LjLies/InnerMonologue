import json, sys
sys.path.insert(0,'.')
import action_test, note_test
real=json.load(open('real.json')); extra={c[0]:c for c in json.load(open('extra_cases.json'))}
S=[]
R={0:1,1:1,2:2,3:1,6:0,7:1,11:1,12:1,13:0,14:0,16:0,18:1,19:0,23:0,24:0,27:1,32:1,36:1,38:0,39:1,41:1}
for i,c in R.items(): S.append([f"real-{i}",real[i][1],real[i][0],None,None,c])
for i in range(14):
    k=f"req-{i}"; c=extra[k]; S.append([k,c[1],c[2],None,c[4],1 if i in (1,2) else 0])
for k,cnt in [("act2-15",1),("act2-17",0),("act3-26",1)]:
    c=extra[k]; S.append([k,c[1],None,None,c[4],cnt])
A=action_test.CASES
IT=lambda n: "Italian" if any(w in n.lower() for w in ("devo","ricord","mia ","oggi","il ")) else "English"
for i,cnt in [(7,1),(3,0),(9,0),(13,0),(14,1),(4,0)]:
    n,e=A[i]; S.append([f"act-{i}",n,IT(n),None,e,cnt])
T=note_test.CASES
tl={11:("Comprare lampadine, colla vinilica e due prolunghe.","Italian",True,0),16:("Ricordami domani di portare il libro a Sara. E anche le chiavi.","Italian",None,1),8:("Tell my psychologist that perhaps my one reason why I get so anxious and have racing thoughts about finishing programs is because I'm scared of for of forgetting the ideas I've had, even though when I recorded them using this very app, I caused a sleepless night, so I'm not sure.","English",False,0)}
for i,(n,l,lst,cnt) in tl.items(): S.append([f"tidy-{i}",n,l,lst,None,cnt])
for j in (0,6,8):
    n,it,lst=T[j]; S.append([f"tidy-{17+j}",n,"Italian" if it else "English",lst,None,0])
S+= [
 ["multi-0","Ricordami alle 5 di chiamare Anna, e alle 7 di prendere le medicine.","Italian",None,"REMIND 17 chiamare Anna; REMIND 19 medicine",2],
 ["multi-1","Remind me tomorrow at 9 to call the bank, and on Friday to pay the rent. Oh and I need to buy stamps.","English",None,"REMIND tomorrow 9 bank; REMIND friday rent; TODO stamps",2],
 ["multi-2","Domani alle 8 c'è la riunione, ricordamelo mezz'ora prima. E ricordami anche stasera di stirare la camicia.","Italian",None,"REMIND domani 7:30 riunione; REMIND stasera camicia",2],
]
json.dump(S,open('subset.json','w'),ensure_ascii=False)
print(len(S), [sum(1 for s in S if s[5]==k) for k in (0,1,2)])
