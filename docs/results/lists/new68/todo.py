# The to-do request (today's actF and the reframed aR) on all 68 notes, to see what every note
# would become if the to-do step ran on it, as suggestions (LjL, 13 Dec).
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import litert_lm
from cases import CASES
D = "/tmp/claude-0/s/454307661184/scratchpad/"
P = {"actF": open(D + "g8/actF.txt").read(), "aR": open(D + "reframe/aR.txt").read()}
L = {"en": "English", "it": "Italian"}
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
out = open(D + "both/todo.jsonl", "a")
for cid, lang, note, want in CASES:
    r = {"id": cid, "want": want, "note": note}
    for k, p in P.items():
        c = engine.create_conversation(system_message=p, sampler_config=SC, max_output_tokens=512)
        r[k] = "".join(x.get("text", "") for x in c.send_message(f"Voice note, in {L[lang]}:\n" + note)["content"]); c.close()
    out.write(json.dumps(r, ensure_ascii=False) + "\n"); out.flush(); print(cid, flush=True)
