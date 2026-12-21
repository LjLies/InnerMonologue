"""runjobs.py MODEL JOBS.jsonl OUT.jsonl — each job {key, system (path), user, max}; greedy; resumes."""
import json, os, sys, time
import litert_lm
model, jobs, out = sys.argv[1:4]
done = {json.loads(l)["key"] for l in open(out)} if os.path.exists(out) else set()
eng = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
sc = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
systems = {}
f = open(out, "a")
for l in open(jobs):
    j = json.loads(l)
    if j["key"] in done: continue
    s = systems.setdefault(j["system"], open(j["system"]).read().strip())
    t = time.time()
    conv = eng.create_conversation(system_message=s, sampler_config=sc, max_output_tokens=j.get("max", 400))
    a = "".join(x.get("text", "") for x in conv.send_message(j["user"])["content"]); conv.close()
    f.write(json.dumps({"key": j["key"], "answer": a, "s": round(time.time() - t, 1)}, ensure_ascii=False) + "\n"); f.flush()
    print(j["key"], round(time.time() - t, 1), flush=True)
