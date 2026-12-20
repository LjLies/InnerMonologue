# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
from pathlib import Path
import runpy, os, json, time, sys
import litert_lm
root=Path(__file__).resolve().parents[3]
battery=root/'docs/results/lists/new68'
cases=runpy.run_path(str(battery/'cases.py'))['CASES']
expand=runpy.run_path(str(root/'tools/action_test.py'))['expansion_cases']
prompt=(Path(__file__).with_name('baseline.txt')).read_text().strip()
addition="Make each TODO and REMIND understandable on its own. Replace pronouns like 'it' or 'them' with what they refer to in the voice note when clear. Never guess or invent a more specific action."
second="Each item will be shown alone. Name the subject of each task explicitly, even when the speaker uses a pronoun or leaves it implicit. Repeat the relevant words from the note. Keep the action as vague or specific as the speaker made it."
variants={'app':prompt,'standalone':prompt.replace('Rules:\n','Rules:\n- '+addition+'\n'),'subject':prompt.replace('Rules:\n','Rules:\n- '+second+'\n')}
third="""Each TODO is read separately, without the note. If a task refers back to something, repeat its name on that line instead of "it", "that", "questo" or "al riguardo". For example, "The sink leaks. I must do something about it" gives "TODO: Do something about the leaking sink". "Il rubinetto perde, devo fare qualcosa al riguardo" gives "TODO: Fare qualcosa per il rubinetto che perde". Use only details from the note."""
variants['example']=prompt.replace('Not what goes in a REMIND.', 'Not what goes in a REMIND. '+third)
retry="{n} items are expected. Write a separate line for each final choice, repeating the verb. If the speaker corrects themselves, omit the rejected item. Keep the speaker's language. Never invent items to reach the count."
samples=[
 ('s1','en','Tell my landlord about the leaking roof. Do something about it.'),
 ('s2','en','I need to tell my landlord about the leaking roof and I need to do something about it.'),
 ('s3','it','Devo parlare con il proprietario del tetto che perde e fare qualcosa al riguardo.'),
 ('s4','it','Devo dire al proprietario che il tetto perde. Devo fare qualcosa per questo.'),
 ('s5','en','I have to finish the report and then send it to Clara.'),
 ('s6','it','Devo finire la relazione e poi mandarla a Chiara.'),
 ('s7','en','My bike has a flat tyre. Remind me tomorrow at ten to fix it.'),
 ('s8','it','La mia bici ha una gomma a terra. Ricordami domani alle dieci di ripararla.'),
 ('s9','en','I need to do something about it.'),
 ('s10','it','Devo fare qualcosa al riguardo.'),
 ('s11','en','I need to call Anna about the boiler and send her the receipt.'),
 ('s12','it','Devo chiamare Anna per la caldaia e mandarle la ricevuta.'),
]
def user(lang,note):
    return 'Voice note, in '+dict(en='English',it='Italian')[lang]+':\n'+note
if __name__=='__main__':
    os.makedirs('cache',exist_ok=True)
    eng=litert_lm.Engine(str(Path('gemma.litertlm').resolve()),backend=litert_lm.Backend.CPU(),max_num_tokens=4096,cache_dir=str(Path('cache').resolve()))
    sampler=litert_lm.SamplerConfig(top_k=1,top_p=1.0,temperature=0.0)
    sessions={}
    def render(c,text):return c.render_message_to_string({'role':'user','content':text})
    def ask(tag,text):
        if tag not in sessions:
            c=eng.create_conversation(system_message=variants[tag],sampler_config=sampler)
            prefix=os.path.commonprefix([render(c,'A'),render(c,'B')])
            base=eng.create_session(sampler_config=sampler,max_output_tokens=300)
            base.run_prefill([prefix])
            sessions[tag]=(c,prefix,base)
        c,prefix,base=sessions[tag]
        full=render(c,text)
        assert full.startswith(prefix)
        session=base.clone()
        try:
            session.run_prefill([full[len(prefix):]])
            return ''.join(session.run_decode().texts).strip()
        finally:session.close()
    out=Path('answers.jsonl')
    done={(r['id'],r['tag']) for r in map(json.loads,out.read_text().splitlines())} if out.exists() else set()
    def trial(id,text,tags):
        for tag in tags:
            if (id,tag) in done: continue
            t=time.monotonic()
            answer=ask(tag,text)
            record=dict(id=id,tag=tag,sent=text,answer=answer,elapsed=round(time.monotonic()-t,2))
            with out.open('a') as f: print(json.dumps(record,ensure_ascii=False),file=f)
            print(id,tag,record['elapsed'],repr(answer),flush=True)
    for i,l,n in samples:
        trial(i,user(l,n),variants)
    for k,(message,_) in enumerate(expand()):
        trial('expand'+str(k),message,['app'])
        if k%2:
            trial('alt'+str(k),retry.format(n=message.split()[0])+'\n\n'+message.split('\n\n')[-1],['app'])
    for i,l,n,w in cases:
        trial(i,user(l,n),variants)
    for c,_,base in sessions.values():
        base.close()
        c.close()
    eng.close()
