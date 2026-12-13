# Counts (tidy request) and the to-do request, current wording against single changes, on the
# lists battery. Gemma 4 E2B, LiteRT-LM, CPU, greedy. One JSON line per note in out.jsonl.
import json, os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import litert_lm
from cases import INFO, TODO
D = "/tmp/claude-0/s/454307661184/scratchpad/"
b2 = open(D + "g8/b2.txt").read(); actF = open(D + "g8/actF.txt").read()
def sub(s, old, new):
    assert old in s, old; return s.replace(old, new, 1)
EX = ' "I need batteries, a ladder and some glue" is 3.'
C = {"b2": b2,
     # without the example list: does it teach counting the things in any list?
     "b2x": sub(b2, ' each counted once:' + EX, ' each counted once.'),
     # the informing list spelled out more
     "b2i": sub(b2, "A list that only informs (a recipe, the steps of a job, what someone said or decided) has no to-dos.",
                "A list that only informs (a recipe or its ingredients, what is somewhere, the steps of a job, what someone said or decided) has no to-dos, unless the speaker says they must get or do those things.")}
S_OLD = "uhm so I called Anna, and remind me on Saturday at ten to take the bike in, oh and I need stamps"
L_OLD = "An idea, a fact, an opinion, what someone else has to do, or something already done is not a TODO."
L_NEW = L_OLD + " A list that only informs (a recipe, the steps of a job, what someone said or decided) has no TODOs, and a request about how to write the note is not a TODO."
A = {"actF": actF,
     # Example 1 no longer adds a verb the speaker didn't say
     "aS": sub(actF, S_OLD, S_OLD.replace("I need stamps", "I need to buy stamps")),
     # the count's rule about lists and write-up requests, given to the to-do request too
     "aL": sub(actF, L_OLD, L_NEW)}
A["aSL"] = sub(A["aS"], L_OLD, L_NEW)
for k, v in {**C, **A}.items(): open(D + f"lists/{k}.txt", "w").write(v)
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user):
    c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=512)
    a = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close(); return a
CATS = "Existing categories: Personal Planning, Technical Discussion\n\n"
L = {"en": "English", "it": "Italian"}
done = {json.loads(l)["id"] for l in open(D + "lists/out.jsonl")} if os.path.exists(D + "lists/out.jsonl") else set()
out = open(D + "lists/out.jsonl", "a")
for kind, cases in (("info", INFO), ("todo", TODO)):
    for cid, lang, note, held in cases:
        if cid in done: continue
        head = f"Voice note, in {L[lang]}:\n"
        r = {"id": cid, "kind": kind, "held": held, "note": note}
        for k, p in C.items(): r[k] = ask(p, CATS + head + note)
        for k, p in A.items(): r[k] = ask(p, head + note)
        out.write(json.dumps(r, ensure_ascii=False) + "\n"); out.flush(); print(cid, flush=True)
