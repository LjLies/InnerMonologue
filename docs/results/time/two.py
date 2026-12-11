import time, litert_lm, datetime as dt, json
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
S = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def txt(r): return "".join(c.get("text","") for c in r["content"]).strip() if isinstance(r, dict) else str(r)
# 1. prefix caching: fresh conversation vs clone of one that has read the instructions
system = open("../actions/p12.txt").read()
note = "Open to-dos:\n1. Buy milk\n\nVoice note:\nremind me tomorrow at five to call Anna"
for _ in range(2):
    c = eng.create_conversation(system_message=system, sampler_config=S, max_output_tokens=60)
    t=time.time(); txt(c.send_message(note)); print(f"fresh: {time.time()-t:.2f}s"); c.close()
base = eng.create_conversation(system_message=system, sampler_config=S, max_output_tokens=60)
t=time.time(); 
try: base.send_message("Open to-dos:\n(none)\n\nVoice note:\nok"); 
except Exception as e: print(e)
print(f"priming: {time.time()-t:.2f}s")
print("tokens in base:", getattr(base, "token_count", "?"))
for _ in range(2):
    c = base.clone()
    t=time.time(); out=txt(c.send_message(note)); print(f"clone: {time.time()-t:.2f}s  {out!r}"); c.close()
