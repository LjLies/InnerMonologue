# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import re,json
src=open('/home/user/InnerSpeech/app/src/main/java/io/github/ljlies/innerspeech/ai/NotePrompt.kt').read()
def triple(after):
    i=src.index(after); a=src.index('"""',i)+3; return src[a:src.index('"""',a)]
import textwrap
style=textwrap.dedent(triple('DEFAULT_STYLE')).strip()
counts='\n'.join(l.split('|',1)[1] for l in triple('private val COUNTS').strip('\n').split('\n') if '|' in l)
sysm='\n'.join(l.split('|',1)[1] for l in triple('fun system(').strip('\n').split('\n') if '|' in l)
sysm=sysm.replace('${if (counts) "REMINDERS: a number\\nTODOS: a number\\n" else ""}','REMINDERS: a number\nTODOS: a number\n').replace('${style.trim()}${if (counts) "\\n\\n" + COUNTS else ""}',style+'\n\n'+counts)
assert '${' not in sysm, sysm
open('/tmp/exp/g/tidy.txt','w').write(sysm)
RULE="\n\nThe request may list names and words the speaker uses. When the transcript has something that sounds like one of them but makes no sense as written, it was misheard: write the listed word, with its spelling. Leave ordinary words that make sense as they are."
open('/tmp/exp/g/tidyrule.txt','w').write(sysm+RULE)
open('/tmp/exp/g/pairs.txt','w').write("""You check a voice note transcribed by speech recognition for misheard names. You get a list of names and words the speaker uses, and the transcript. Speech recognition doesn't know these names, so it often writes other words that sound like them.

Find the places in the transcript where one of the listed names was said but something else that sounds like it was written. For each, answer with one line:
the words as written in the transcript => the name as spelled in the list

Judge by the sound and by the meaning: the name must sound like what is written, and must fit there better. Ordinary words that make sense where they are were not misheard: leave them. Most transcripts have few or no misheard names. If there are none, answer NONE.""")
W="Claude, AiutaMi, LjL-Droid, F-Droid, TrasportaMi, Valetudo, Euclido, Gemma, Parakeet, InTime, CheckLater, Keyfob, WakeBridge, Loop Habits, Inner Speech, Alta Valcamonica"
CATS="Personal Planning, App coding, Health, Technical Discussion, Shopping, General, Language, Cooking, Coding projects, Dreams, Home, History"
# (id, transcript, names that should come out, words that must stay; Italian?)
C=[
('log1',"Get Claude to anonymimize my health data from Lose habits. And ask to also include air pressure and wind and humidity for Milan and Alta Valcamonica. And then specify that we need to reconnect all the data back using scripts locally.",["Loop Habits","Claude"],[]),
('log2',"Got Claude to make a separate version of the Ayuta Me app. Before the reset.",["AiutaMi","Claude"],[]),
('log3',"We still need to research a glossary for inner speech. Or to nudge our own para keet model.",["Parakeet"],[]),
('log4',"Tell Cloud that our LGL droid repository must keep more versions of apps, and especially more when they are separate beta apps.",["Claude","LjL-Droid"],[]),
('log5',"When reaching the chosen facility, iotomy should nudge operators with DTS towards looking at patient health data with medications, allergies, and so on.",["AiutaMi"],[]),
('log6',"Later today I want to merge Valitudo change into Euclido. And make a release.",["Valetudo","Euclido"],[]),
('log7',"Later today you remind me to merge about two changes into Euclido and release.",["Euclido"],[]),
('old1',"I think Jamma should write the title again when the note is corrected.",["Gemma"],[]),
('old2',"The new version of Transport Amy is on Froid already.",["TrasportaMi","F-Droid"],[]),
('it1',"Chiedi a Cloud di aggiornare Valletudo sul robot domani mattina.",["Claude","Valetudo"],[]),
('c1',"The clouds were low this morning, and I lost my habits of walking before breakfast.",[],["clouds","habits"]),
('c2',"I have about two hours before the meeting, so I will buy bread, milk and a jam jar.",[],["about two hours","jam jar"]),
('c3',"Did all ancient societies confine lepers outside of cities walls?",[],[]),
('c4',"We should back up the photos to the cloud, because the phone is almost full.",[],["the cloud"]),
('c5',"My neighbour has a parrot and two canaries, and they wake me up at six.",[],["parrot"]),
('c6',"Se puoi, aiutami a portare la spesa, perché le borse sono pesanti.",[],["aiutami"]),
('c7',"Remind me to check later if the oven is off, and to put the key on the hook.",[],["check later"]),
('c8',"The bus came in time, and the driver was a real gem, he helped me with the pram.",[],["in time","gem"]),
('c9',"Devo comprare il latte, le uova e il pane, e poi chiamare il dentista.",[],[]),
('c10',"I dreamt of an android that could transport me anywhere, even inside my own thoughts.",[],["android","transport me"]),
]
jobs=[]
for i,t,n,k in C:
    lang='Italian' if i in('it1','c6','c9') else 'English'
    base=f"Existing categories: {CATS}\n\nVoice note, in {lang}:\n{t}"
    gl=f"Names and words the speaker uses: {W}\n\n"
    for v,s,u in (('A','tidy',base),('B','tidy',gl.replace('uses:','uses (speech recognition often mishears them):')+base),('C','tidyrule',gl+base),('D','pairs',f"Names and words: {W}\n\nTranscript, in {lang}:\n{t}")):
        jobs.append(dict(key=f'{v}/{i}',system=f'/tmp/exp/g/{s}.txt',user=u,max=300 if v!='D' else 80))
json.dump([dict(id=i,text=t,names=n,keep=k) for i,t,n,k in C],open('/tmp/exp/g/cases.json','w'),ensure_ascii=False,indent=1)
for v in 'ABCD': open(f'/tmp/exp/g/{v}.jsonl','w').write('\n'.join(json.dumps(j,ensure_ascii=False) for j in jobs if j['key'][0]==v)+'\n')
