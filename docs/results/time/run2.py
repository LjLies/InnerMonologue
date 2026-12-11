import sys, time, litert_lm
sys.path.insert(0, "../tool/c"); from cases import CASES
import re
# step-1 outputs from p12 (what) are approximated by the case's reminder text given by hand
WHAT = {}
A2 = """A voice note, in English or Italian, asks for a reminder. Find the words in it that say when, and rewrite them into one of these forms, in English. Answer with the form only.
- in N minutes
- in N hours
- DAY TIME, where DAY is one of: today, tomorrow, after tomorrow, a weekday (monday … sunday), next WEEKDAY, in N days, next week, DD/MM; and TIME is HH:MM in 24 hours, morning, afternoon, evening, same time, or nothing.

Examples:
"ricordami tra mezz'ora di girare l'arrosto" -> in 30 minutes
"remind me the day after tomorrow at 5 to call Bea" -> after tomorrow 17:00
"giovedì sera ricordami il compleanno" -> thursday evening
"remind me on 3 January at 10 about the tax" -> 03/01 10:00
"a quest'ora domani ricordami di richiamare" -> tomorrow same time"""
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
for note, exp in CASES:
    conv = eng.create_conversation(system_message=A2, sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=40)
    t0=time.time(); r = conv.send_message(note)
    text = "".join(c.get("text","") for c in r["content"]).strip()
    print(f"{text!r:32} <- {note[:90]}  ({time.time()-t0:.1f}s)", flush=True)
    conv.close()
