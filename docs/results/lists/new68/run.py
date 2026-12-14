# Runs the tidy request (with counts) on cases.py for each prompt file given; one JSON line per
# note and prompt in out.jsonl. Gemma 4 E2B, CPU, greedy.
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import litert_lm
from cases import CASES
D = "/tmp/claude-0/s/454307661184/scratchpad/"
L = {"en": "English", "it": "Italian"}
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
done = {(json.loads(l)["id"], json.loads(l)["prompt"]) for l in open(D + "both/out.jsonl")} if os.path.exists(D + "both/out.jsonl") else set()
out = open(D + "both/out.jsonl", "a")
for f in sys.argv[1:]:
    system = open(f).read(); name = os.path.basename(f)
    for cid, lang, note, want in CASES:
        if (cid, name) in done: continue
        c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=768)
        a = "".join(x.get("text", "") for x in c.send_message("Existing categories: Personal Planning, Technical Discussion\n\nVoice note, in " + L[lang] + ":\n" + note)["content"]); c.close()
        out.write(json.dumps({"id": cid, "prompt": name, "want": want, "note": note, "answer": a}, ensure_ascii=False) + "\n"); out.flush()
        print(cid, name, flush=True)
