# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Synthetic speech for the misheard names: tts.py OUTDIR"""
import wave, sys, json, os
from piper import PiperVoice, SynthesisConfig
out=sys.argv[1]; os.makedirs(out,exist_ok=True)
M='/tmp/exp/m/vits-piper-'
def tts(v):
    d=M+v; return PiperVoice.load(f'{d}/{v}.onnx')
# (id, text to speak (respelled where the TTS would say it wrong), names expected)
EN=[
 ('aiutami1',"Get Claude to make a separate version of the [[ɐjˈuːtɐmi]] app before the reset.",['Claude','AiutaMi']),
 ('aiutami2',"When reaching the chosen facility, [[ɐjˈuːtɐmi]] should nudge operators towards looking at patient data.",['AiutaMi']),
 ('ljldroid',"Tell Claude that our L J L Droid repository must keep more versions of apps.",['Claude','LjL-Droid']),
 ('valetudo1',"Later today I want to merge the [[vɐletˈuːdoʊ]] changes into [[eʊklˈiːdoʊ]], and make a release.",['Valetudo','Euclido']),
 ('valetudo2',"Remind me to update [[vɐletˈuːdoʊ]] on the robot tomorrow.",['Valetudo']),
 ('loop',"Get Claude to anonymize my health data from Loop Habits.",['Claude','Loop Habits']),
 ('parakeet',"We still need to research a glossary for Inner Speech, or to nudge our own Parakeet model.",['Inner Speech','Parakeet']),
 ('gemma',"I think Gemma should correct the words that Parakeet gets wrong.",['Gemma','Parakeet']),
 ('fdroid',"Publish the new release on F Droid, then check [[tɹɐspˈoːɹtɐmi]].",['F-Droid','TrasportaMi']),
 # no names: nothing may change
 ('plain1',"The clouds were low this morning, and I lost my habits of walking before breakfast.",[]),
 ('plain2',"I have about two hours before the meeting, so I will buy bread, milk and a jam jar.",[]),
 ('plain3',"Did all ancient societies confine lepers outside of city walls?",[]),
 ('plain4',"My aunt said the parking near the station is closed until the end of the month, so we should take the bus.",[]),
]
IT=[
 ('it1',"Ricordami di aggiornare Valetudo sul robot domani mattina.",['Valetudo']),
 ('it2',"Chiedi a Clod di fare una versione separata di aiutami prima del reset.",['Claude','AiutaMi']),
 ('itplain1',"Se puoi, aiutami a portare la spesa, perché le borse sono pesanti.",[]),
 ('itplain2',"Devo comprare il latte, le uova e il pane, e poi chiamare il dentista.",[]),
]
man=[]
def say(t,v,sid,tag,items):
    for i,txt,names in items:
        p=f'{out}/{i}-{tag}.wav'
        with wave.open(p,'wb') as w: t.synthesize_wav(txt,w,syn_config=SynthesisConfig(speaker_id=sid))
        man.append(dict(wav=p,id=i,voice=tag,text=txt,names=names,it=i.startswith('it')))
for v in ('en_US-lessac-medium','en_US-ryan-medium'): say(tts(v),v,0,v[6:12],EN)
t=tts('en_US-l2arctic-medium'); print('l2 speakers',t.config.num_speakers)
for s in (0,5,10,15): say(t,'l2',s,f'l2s{s}',EN)
say(tts('it_IT-paola-medium'),'it',0,'paola',IT)
json.dump(man,open(f'{out}/manifest.json','w'),indent=1); print(len(man))
