"""Run the ACTIONS system prompts on labelled notes. Usage: run.py MODEL OUT.jsonl PROMPT... -- CASES..."""
import json, os, sys, time
import litert_lm
L = {"en": "English", "it": "Italian", "de": "German", "fr": "French", "es": "Spanish", "zh": "Chinese"}
args = sys.argv[1:]
model, out = args[0], args[1]
sep = args.index("--")
prompts, casefiles = args[2:sep], args[sep + 1:]
cases = [json.loads(l) for f in casefiles for l in open(f) if l.strip()]
done = set()
if os.path.exists(out):
    done = {(r["id"], r["prompt"]) for r in map(json.loads, open(out))}
engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
sc = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
f = open(out, "a")
for p in prompts:
    system = open(p).read().strip(); name = os.path.basename(p)
    for c in cases:
        if (c["id"], name) in done: continue
        t = time.time()
        conv = engine.create_conversation(system_message=system, sampler_config=sc, max_output_tokens=400)
        msg = f"Voice note, in {L[c['lang']]}:\n{c['note'].strip()}"
        a = "".join(x.get("text", "") for x in conv.send_message(msg)["content"]); conv.close()
        f.write(json.dumps({"id": c["id"], "prompt": name, "answer": a, "s": round(time.time() - t, 1)}, ensure_ascii=False) + "\n"); f.flush()
        print(c["id"], name, round(time.time() - t, 1), flush=True)
