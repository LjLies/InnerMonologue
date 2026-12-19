"""Run TIDY system prompts. Usage: tidy.py MODEL OUT PROMPT... -- CASES"""
import json, os, sys, time
import litert_lm
L = {"en": "English", "it": "Italian"}
a = sys.argv[1:]; sep = a.index("--")
model, out, prompts, files = a[0], a[1], a[2:sep], a[sep+1:]
cases = [json.loads(l) for f in files for l in open(f) if l.strip()]
done = {(r["id"], r["prompt"]) for r in map(json.loads, open(out))} if os.path.exists(out) else set()
eng = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
sc = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
f = open(out, "a")
CATS = os.environ.get("CATS", "Work, Shopping, Ideas, Home, Health, Finance, Family, Technical Discussion")
NOLANG = os.environ.get("NOLANG") == "1"
TAG = os.environ.get("TAG", "")
for p in prompts:
    system = open(p).read().strip(); name = os.path.basename(p) + TAG
    for c in cases:
        if (c["id"], name) in done: continue
        conv = eng.create_conversation(system_message=system, sampler_config=sc, max_output_tokens=700)
        head = "Voice note:" if NOLANG else f"Voice note, in {L[c['lang']]}:"
        msg = f"Existing categories: {CATS}\n\n{head}\n{c['note'].strip()}"
        ans = "".join(x.get("text", "") for x in conv.send_message(msg)["content"]); conv.close()
        f.write(json.dumps({"id": c["id"], "prompt": name, "answer": ans}, ensure_ascii=False) + "\n"); f.flush()
