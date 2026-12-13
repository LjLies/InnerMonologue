# The to-do request reframed (LjL, 13 Dec): its first line asked for "what the speaker asks for",
# which a request about the note also is. aR: says what a to-do is (the speaker's own, later) and
# that another step writes the note and takes its requests. aT: today's request given the tidied
# note (b2's NOTE) instead of the transcript. aRT: both. On the lists battery and the instruction
# notes. Gemma 4 E2B, CPU, greedy.
import json, re, litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
actF = open(D + "g8/actF.txt").read()
OLD = "You read a transcribed voice note and find what the speaker asks for. The app can keep a to-do list and set reminders that ring at a time."
NEW = ("You read a transcribed voice note and find the things the speaker has to do or get themselves, later, and the reminders the speaker asks the app for. "
       "The app keeps a to-do list and sets reminders that ring at a time. The note itself is written by another step, which also takes care of any request about how to write it "
       "(as a list, in another language, a name corrected, a shorter title): such a request is not a TODO.")
assert OLD in actF; aR = actF.replace(OLD, NEW)
open(D + "reframe/aR.txt", "w").write(aR)
L = {"en": "English", "it": "Italian"}
notes = []  # id, language, transcript, tidied note
for l in open(D + "lists/out.jsonl"):
    r = json.loads(l)
    from_cases = None
    notes.append((r["id"], r, r["note"]))
import sys; sys.path.insert(0, D + "lists"); from cases import INFO, TODO
lang = {c[0]: L[c[1]] for c in INFO + TODO}
for l in open(D + "instr/out.jsonl"):
    r = json.loads(l); notes.append((r["id"], r, r["note"]))
ilang = {"nonna", "marco", "calcola", "riassumi", "pennarelli", "torta", "rossi", "titolo"}
def tidied(r):
    m = re.search(r"NOTE:\s*\n?(.*)", r["b2"], re.S); return m.group(1).strip() if m else r["note"]
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user):
    c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=512)
    a = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close(); return a
out = open(D + "reframe/out.jsonl", "a")
for cid, r, note in notes:
    lg = lang.get(cid) or ("Italian" if cid in ilang else "English")
    head = f"Voice note, in {lg}:\n"; t = tidied(r)
    o = {"id": cid, "note": note, "tidied": t,
         "actF": r.get("actF") or ask(actF, head + note),
         "aR": ask(aR, head + note), "aT": ask(actF, head + t), "aRT": ask(aR, head + t)}
    out.write(json.dumps(o, ensure_ascii=False) + "\n"); out.flush(); print(cid, flush=True)
