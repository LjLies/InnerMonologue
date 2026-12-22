# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import json
C=json.load(open('/tmp/exp/g/cases.json'))
p=open('/tmp/exp/g/pairs.txt').read()
ex="""

Example. Names: Sforza, Nextcloud, Piwigo
Transcript: Ask Sports to move the photos from next cloud to P. Vigo before the match.
Answer:
Sports => Sforza
next cloud => Nextcloud
P. Vigo => Piwigo

Example. Names: Sforza, Nextcloud, Piwigo
Transcript: I like sports, and the next cloud we saw looked like a dog.
Answer:
NONE"""
open('/tmp/exp/g/pairsex.txt','w').write(p+ex)
W="Claude, AiutaMi, LjL-Droid, F-Droid, TrasportaMi, Valetudo, Euclido, Gemma, Parakeet, InTime, CheckLater, Keyfob, WakeBridge, Loop Habits, Inner Speech, Alta Valcamonica"
# what each is, in a few words; what it was heard as before. The mishearings are not the test's own.
N="""Claude (AI assistant; heard before as Clod, Claw)
AiutaMi (app; heard before as Utami, Ayutami)
LjL-Droid (app repository; heard before as LJ Android)
F-Droid (app store; heard before as F Droid)
TrasportaMi (app; heard before as Trasportomy)
Valetudo (robot vacuum software; heard before as Voletuto)
Euclido (app; heard before as Opledo)
Gemma (language model; heard before as Jemma)
Parakeet (speech recognition model; heard before as Parrokit)
InTime (time parser)
CheckLater (app)
Keyfob (app)
WakeBridge (app)
Loop Habits (habit tracking app)
Inner Speech (voice notes app)
Alta Valcamonica (valley)"""
for v,s,w in (('E','pairsex',W),('F','pairsex',N)):
    with open(f'/tmp/exp/g/{v}.jsonl','w') as f:
        for c in C:
            l='Italian' if c['id'] in('it1','c6','c9') else 'English'
            sep=' ' if v=='E' else '\n'
            f.write(json.dumps(dict(key=f"{v}/{c['id']}",system=f'/tmp/exp/g/{s}.txt',user=f"Names and words:{sep}{w}\n\nTranscript, in {l}:\n{c['text']}",max=80),ensure_ascii=False)+'\n')
