import sys, re, json, time
sys.path.insert(0, "/home/user/InnerMonologue/tools")
import time_test as T, litert_lm
from ctx import NOTES, lang
NAMES = {"it": "Italian", "en": "English", "de": "German", "fr": "French", "es": "Spanish"}
eng = litert_lm.Engine(sys.argv[1], backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user, n=80):
    c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=n)
    t = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close(); return t.strip()
def fields(note, when, what):
    u = f"Voice note: {note}\n" + (f"When: {when}\n" if when is not None else "") + f"Reminder: {what}"
    a = ask(T.json_system(), u)
    m = re.search(r"\{.*?\}", a, re.S)
    try: return T.resolve(json.loads(m.group(0))), a
    except Exception: return "bad", a
cases = T.CASES + [("in three quarters of an hour", "2026-12-10 16:05")]
for name in sys.argv[2:]:
    system = open(name).read()
    score = {"when": 0, "note": 0}; t0 = time.time()
    for e, want in cases:
        l = lang(e); note = NOTES[l].format(e=e)
        a = ask(system, f"Open to-dos:\n(none)\n\nVoice note, in {NAMES[l]}:\n{note}")
        m = re.search(r"REMIND:\s*(.*?)\s*\|\s*(.*)", a)
        if not m: print("NO REMIND", e, "|", a.replace("\n"," / ")); continue
        when, what = m.group(1), m.group(2)
        g1, a1 = fields(note, when, what); g2, a2 = fields(note, None, what)
        score["when"] += g1 == want; score["note"] += g2 == want
        print(f"{'ok' if g1==want else 'XX'} {'ok' if g2==want else 'XX'} {e!r:42} when={when!r:30} {a1 if g1!=want else ''} || {a2 if g2!=want else ''}", flush=True)
    print(name, score, "of", len(cases), f"{(time.time()-t0)/len(cases):.1f} s", flush=True)
